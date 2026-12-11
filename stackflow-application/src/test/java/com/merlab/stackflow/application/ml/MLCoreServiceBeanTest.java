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
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.CatalogEntry.Kind;
import com.merlab.stackflow.domain.ml.CatalogQuery;
import com.merlab.stackflow.domain.ml.ExampleRun;
import com.merlab.stackflow.ports.MerLabCorePort;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link MLCoreServiceBean} and the {@link ExampleJobHandler} on top of it. */
class MLCoreServiceBeanTest {

    private final MerLabCorePort merLabCore = mock(MerLabCorePort.class);
    private final MLCoreServiceBean service = new MLCoreServiceBean(merLabCore);
    private final ExampleJobHandler handler = new ExampleJobHandler(service);

    private static CatalogEntry entry(String id, Kind kind, boolean executable) {
        return new CatalogEntry(id, kind, List.of(), id, "c", "d", "IMPLEMENTED", List.of(), executable);
    }

    @BeforeEach
    void catalog() {
        lenient().when(merLabCore.catalog()).thenReturn(List.of(entry("a.KMeans", Kind.ALGORITHM, false),
                entry("a.Signal", Kind.COMPONENT, false), entry("KMeans", Kind.EXAMPLE, true),
                entry("Window", Kind.EXAMPLE, false)));
    }

    private static List<String> ids(List<CatalogEntry> entries) {
        return entries.stream().map(CatalogEntry::id).toList();
    }

    @Test
    void theListsAreSeparate() {
        assertEquals(List.of("a.KMeans"), ids(service.algorithms(CatalogQuery.ALL)));
        assertEquals(List.of("a.Signal"), ids(service.components(CatalogQuery.ALL)));
        assertEquals(List.of("KMeans"), ids(service.examples(CatalogQuery.ALL)));
        assertEquals(4, service.catalog(CatalogQuery.ALL).size());
        assertEquals(List.of("a.KMeans", "KMeans"), ids(service.catalog(new CatalogQuery("kmeans", null, null))));
    }

    @Test
    void oneEntry() {
        assertEquals("a.KMeans", service.algorithm("A.kmeans").id());
        assertEquals("a.Signal", service.algorithm("a.Signal").id());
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
