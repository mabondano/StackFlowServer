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
package com.merlab.stackflow.adapter.merlabcore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.AlgorithmNotExecutableException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.ExampleRun;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** {@link MerLabCoreAdapter}: the 41 operations and the health of the real MerLabCore. */
class MerLabCoreAdapterTest {

    private final MerLabCoreAdapter adapter = new MerLabCoreAdapter();

    @Test
    void merLabCoreWorks() {
        assertEquals(EngineHealth.of("merlabcore", HealthState.UP), adapter.health());
    }

    @Test
    void offersEveryRpnOperation() {
        Map<String, OperationDescriptor> byToken = adapter.listRpnOperations().stream()
                .collect(Collectors.toMap(OperationDescriptor::token, Function.identity()));
        assertEquals(41 + 9, byToken.size(), "and the words of StackWords");
        assertEquals(new OperationDescriptor("fft", "fft", "Transform", 1, "Computes the FFT of a signal (radix-2).",
                "sig1 fft", OperationSource.MERLABCORE_RPN, false), byToken.get("fft"));
        assertEquals(List.of("save"),
                byToken.values().stream().filter(OperationDescriptor::sideEffects).map(OperationDescriptor::token)
                        .sorted().toList());
    }

    /** Every entry of the catalog is in exactly one list, so nothing gets lost (DA-008). */
    @Test
    void theCatalogIsComplete() {
        Map<CatalogEntry.Kind, Long> count = adapter.catalog().stream()
                .collect(Collectors.groupingBy(CatalogEntry::kind, Collectors.counting()));
        assertEquals(Map.of(CatalogEntry.Kind.ALGORITHM, 333L, CatalogEntry.Kind.COMPONENT, 109L,
                CatalogEntry.Kind.EXAMPLE, 302L), count); // 296 of MerLabCore and 6 it does not list (E32.1)
        Map<String, CatalogEntry> byId = adapter.catalog().stream()
                .collect(Collectors.toMap(CatalogEntry::id, Function.identity()));
        for (String helper : List.of("com.merlab.signals.core.Signal", "com.merlab.signals.ml.GraphDataSet",
                "com.merlab.signals.nn.trainer.ModelTrainer", "com.merlab.signals.plot.SignalPlotter")) {
            assertEquals(CatalogEntry.Kind.COMPONENT, byId.get(helper).kind(), helper);
        }
        assertEquals(CatalogEntry.Kind.ALGORITHM, byId.get("com.merlab.signals.core.StatisticalProcessor").kind());
    }

    @Test
    void theDemosThatOpenAWindowStayInTheIde() {
        List<String> demos = adapter.catalog().stream().filter(entry -> entry.kind() == CatalogEntry.Kind.EXAMPLE)
                .map(CatalogEntry::id).toList();
        assertTrue(demos.containsAll(DesktopDemos.keys()), "a key that MerLabCore no longer has");
        assertEquals(273, adapter.catalog().stream().filter(entry -> demos.contains(entry.id()) && entry.executable())
                .count());
        assertThrows(AlgorithmNotExecutableException.class, () -> adapter.runExample("MLPReg1"));
        assertThrows(AlgorithmNotExecutableException.class, () -> adapter.runExample("LogRegSimpleAlternative"));
        assertThrows(AlgorithmNotExecutableException.class, () -> adapter.runExample("LLMExampleDemo3"));
        assertTrue(adapter.runExample("LLMExampleDemo2").console().contains("LLMResponse"), "a demo the catalog does not list");
        assertThrows(NotFoundException.class, () -> adapter.runExample("KMeans3"));
        assertThrows(NotFoundException.class, () -> adapter.runExample("com.merlab.signals.ml.KMeansProcessor2"));
    }

    @Test
    void runsADemo() {
        adapter.health(); // installs the quiet console
        PrintStream console = System.out;
        ExampleRun run = adapter.runExample("kmeans");
        assertTrue(run.chartHtml().contains("https://cdn.plot.ly/plotly"), "the page finds the Plotly library");
        assertFalse(run.console().isBlank());
        assertNull(adapter.runExample("GGNN").chartHtml());
        assertSame(console, System.out, "the console is back");
    }

    /** The reason is clear and does not show where the server keeps its files. */
    @Test
    void aFailedDemoSaysWhy() {
        assertEquals("The demo RealDataFromDB failed: Missing database config: "
                + Path.of("config", "local-db.properties") + ". Copy config/local-db.example.properties to "
                + "config/local-db.properties and adjust it.", reason("RealDataFromDB"));
        assertEquals("The demo TestDLL failed: no LlamaCppLoader in java.library.path", reason("TestDLL"));
    }

    private String reason(String key) {
        return assertThrows(UnprocessableResultException.class, () -> adapter.runExample(key)).getMessage();
    }

    @Test
    void offersTheAlgorithmsAsOperations() {
        Map<String, OperationDescriptor> byToken = adapter.listAlgorithms().stream()
                .collect(Collectors.toMap(OperationDescriptor::token, Function.identity()));
        assertEquals(333, byToken.size());
        OperationDescriptor kMeans = byToken.get("com.merlab.signals.ml.KMeansProcessor2");
        assertEquals("KMeansProcessor2", kMeans.name());
        assertEquals(OperationSource.MERLABCORE_ALGORITHM, kMeans.source());
        assertTrue(byToken.keySet().stream().allMatch(token -> token.length() <= 100), "the limit of OperationDTO");
    }

    /** The example of an operation shows as many arguments as it takes. */
    @Test
    void theExamplesAreComplete() {
        for (OperationDescriptor operation : adapter.listRpnOperations()) {
            String example = operation.example().replaceAll("\"[^\"]*\"", "text");
            assertTrue(example.endsWith(operation.token()), example);
            assertEquals(operation.arity() + 1, example.split(" ").length, example);
        }
    }
}
