/*
 * Copyright 2026 Merly Abondano
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.merlab.stackflow.application.ml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.AlgorithmNotExecutableException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry.Kind;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.CatalogQuery;
import com.merlab.stackflow.domain.ml.ExampleRun;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.SignalStore;
import com.merlab.stackflow.ports.StoredData;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link MLCoreServiceBean} and the {@link ExampleJobHandler} on top of it. */
class MLCoreServiceBeanTest {

    private final MerLabCorePort merLabCore = mock(MerLabCorePort.class);
    private final MLCoreServiceBean service = new MLCoreServiceBean(merLabCore);
    private final SignalStore signals = mock(SignalStore.class);
    private final StoredData data = mock(StoredData.class);
    private final ExampleJobHandler handler = new ExampleJobHandler(service);
    private final AlgorithmJobHandler algorithms = new AlgorithmJobHandler(service, signals,
            mock(LocalModelService.class), data);

    private static CatalogEntry entry(String id, Kind kind, boolean executable) {
        return new CatalogEntry(id, kind, List.of(), id, "c", "d", "IMPLEMENTED", List.of(), executable);
    }

    @BeforeEach
    void catalog() {
        lenient().when(merLabCore.catalog()).thenReturn(List.of(entry("a.KMeans", Kind.ALGORITHM, true),
                entry("a.Genetic", Kind.ALGORITHM, false),
                entry("a.Signal", Kind.COMPONENT, false), entry("KMeans", Kind.EXAMPLE, true),
                entry("Window", Kind.EXAMPLE, false)));
    }

    private static List<String> ids(List<CatalogEntry> entries) {
        return entries.stream().map(CatalogEntry::id).toList();
    }

    @Test
    void theListsAreSeparate() {
        assertEquals(List.of("a.KMeans", "a.Genetic"), ids(service.algorithms(CatalogQuery.ALL)));
        assertEquals(List.of("a.Signal"), ids(service.components(CatalogQuery.ALL)));
        assertEquals(List.of("KMeans"), ids(service.examples(CatalogQuery.ALL)));
        assertEquals(5, service.catalog(CatalogQuery.ALL).size());
        assertEquals(List.of("a.KMeans", "KMeans"), ids(service.catalog(new CatalogQuery("kmeans", null, null))));
    }

    @Test
    void oneEntry() {
        assertEquals("a.KMeans", service.algorithm("A.kmeans").id());
        assertEquals("a.Signal", service.algorithm("a.Signal").id());
        assertEquals(Optional.empty(), service.shape("a.Signal"));
        AlgorithmShape shape = new AlgorithmShape(List.of(), List.of());
        when(merLabCore.describeAlgorithm("a.KMeans")).thenReturn(shape);
        assertEquals(Optional.of(shape), service.shape("A.KMEANS"));
        assertThrows(NotFoundException.class, () -> service.algorithm("KMeans"));
        assertEquals("KMeans", service.example("kmeans").id());
        assertThrows(NotFoundException.class, () -> service.example("a.KMeans"));
        assertThrows(AlgorithmNotExecutableException.class, () -> service.example("Window"));
    }

    @Test
    void theJobRunsTheDemo() {
        when(merLabCore.runExample("KMeans")).thenReturn(new ExampleRun("k=3", "<html>"), new ExampleRun("k=3", null));
        JobContext context = mock(JobContext.class);
        assertEquals(JobResult.success(Map.of("success", true, "consoleOutput", "k=3", "chartHtml", "<html>")),
                handler.execute(Map.of("key", "kmeans"), context));
        assertEquals(JobResult.success(Map.of("success", true, "consoleOutput", "k=3")),
                handler.execute(Map.of("key", "KMeans"), context));
        when(merLabCore.runExample("KMeans")).thenThrow(new UnprocessableResultException("no file", null));
        assertThrows(UnprocessableResultException.class, () -> handler.execute(Map.of("key", "KMeans"), context));
    }

    private static Map<String, Object> payload(String algorithm, Object actions) {
        return Map.of("algorithm", algorithm, "params", Map.of("k", 2), "actions", actions);
    }

    @Test
    void theJobRunsTheAlgorithm() {
        AlgorithmRun run = new AlgorithmRun("a.KMeans", null, Map.of("k", 2), List.of(
                new AlgorithmRun.Action("train", Map.of("x", 1), "T", Map.of("rate", 0.1), 5)));
        Map<String, Object> payload = payload("a.kmeans", List.of(Map.of("name", "train", "data", Map.of("x", 1),
                "trainer", "T", "trainerParams", Map.of("rate", 0.1), "errorEvery", 5)));
        algorithms.validate(payload);
        verify(merLabCore).checkAlgorithm(run);
        when(merLabCore.runAlgorithm(run)).thenReturn(new AlgorithmOutcome(
                List.of(new AlgorithmOutcome.ActionResult("train", null, List.of(0.5))), Map.of("labels", List.of(1))));
        assertEquals(JobResult.success(Map.of("success", true, "results", List.of(Map.of("name", "train", "errors",
                List.of(0.5))), "state", Map.of("labels", List.of(1)))), algorithms.execute(payload, mock(JobContext.class)));
    }

    /** What the algorithm wants to save belongs to who created the job. */
    @Test
    void aStoredSignalGivesItsNumbers() {
        when(data.load("ana", "signal:12")).thenReturn(StackElement.vector(List.of(1.0, 2.0)));
        JobContext context = mock(JobContext.class);
        when(context.username()).thenReturn("ana");
        AlgorithmRun expected = new AlgorithmRun("a.KMeans", null, null,
                List.of(AlgorithmRun.Action.of("fit", Map.of("input", List.of(1.0, 2.0), "name", "signal: 12"))));
        when(merLabCore.runAlgorithm(expected)).thenReturn(new AlgorithmOutcome(List.of(), Map.of(), List.of()));
        Map<String, Object> payload = Map.of("algorithm", "a.KMeans", "actions",
                List.of(Map.of("name", "fit", "data", Map.of("input", "signal:12", "name", "signal: 12"))));

        algorithms.validate(payload);
        algorithms.execute(payload, context);

        verify(merLabCore).runAlgorithm(expected);
    }

    @Test
    void theJobStoresTheSignals() {
        StackElement signal = StackElement.signal(List.of(1.0, 2.0));
        when(merLabCore.runAlgorithm(any())).thenReturn(new AlgorithmOutcome(List.of(), Map.of(), List.of(signal)));
        when(signals.together(any())).thenAnswer(call -> call.<Supplier<Object>>getArgument(0).get());
        when(signals.save("anna", signal)).thenReturn("signal:12");
        JobContext context = mock(JobContext.class);
        when(context.username()).thenReturn("anna");
        assertEquals(JobResult.success(Map.of("success", true, "results", List.of(), "state", Map.of(), "saved",
                List.of("signal:12"))), algorithms.execute(payload("a.kmeans", List.of()), context));
    }

    @Test
    void aWrongAlgorithmGivesNoJob() {
        List<Object> none = List.of();
        for (Map<String, Object> wrong : List.<Map<String, Object>>of(Map.of(), payload(" ", none), payload("a.KMeans", 3),
                payload("a.KMeans", List.of("fit")), payload("a.KMeans", List.of(Map.of())),
                payload("a.KMeans", List.of(Map.of("name", "fit", "data", 3))),
                payload("a.KMeans", List.of(Map.of("name", "fit", "epochs", 3))), Map.of("algorithm", "a.KMeans", "k", 2))) {
            assertThrows(ValidationFailedException.class, () -> algorithms.validate(wrong), wrong.toString());
        }
        assertThrows(NotFoundException.class, () -> algorithms.validate(payload("KMeans", none)));
        assertEquals("a.Signal only helps the algorithms; it calculates nothing", assertThrows(
                AlgorithmNotExecutableException.class, () -> algorithms.validate(payload("a.Signal", none))).getMessage());
        assertEquals("a.Genetic needs a formula, which is not possible yet", assertThrows(
                AlgorithmNotExecutableException.class, () -> algorithms.validate(payload("a.Genetic", none))).getMessage());
        verify(merLabCore, never()).checkAlgorithm(any());
    }

    @Test
    void aWrongInputGivesNoJob() {
        for (Map<String, Object> wrong : List.<Map<String, Object>>of(Map.of(), Map.of("key", ""), Map.of("key", 3),
                Map.of("key", "KMeans", "k", 3))) {
            assertThrows(ValidationFailedException.class, () -> handler.validate(wrong), wrong.toString());
        }
        assertThrows(NotFoundException.class, () -> handler.validate(Map.of("key", "x")));
        assertThrows(AlgorithmNotExecutableException.class, () -> handler.validate(Map.of("key", "Window")));
        handler.validate(Map.of("key", "KMeans"));
        verify(merLabCore, never()).runExample(any());
    }
}
