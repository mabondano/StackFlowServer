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
package com.merlab.stackflow.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.pipeline.PipelineRun.UsedData;
import com.merlab.stackflow.scenario.Comparison.Difference;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link ScenarioComparator} (GSM7.1). */
class ScenarioComparatorTest {

    private static final Map<String, Object> CONFIG = Map.of("cutoff", 0.2);

    private static SavedRun run(long id, List<Map<String, Object>> outputs, Map<String, Double> metrics) {
        return run(id, "norm", CONFIG, "ab", outputs, metrics);
    }

    private static SavedRun run(long id, String operation, Map<String, Object> config, String print,
            List<Map<String, Object>> outputs, Map<String, Double> metrics) {
        return new SavedRun(id, 5, "job", "COMPLETED", 1L, 4L, 3, "FIXED",
                List.of(PipelineStep.of(StepKind.RPN, operation)), config, List.of(new UsedData("signal:" + id, print)),
                outputs, metrics, null, null, null, null);
    }

    private static Map<String, Object> element(String type, Object value) {
        return Map.of("type", type, "value", value);
    }

    private static Comparison compare(Object a, Object b, double tolerance) {
        return ScenarioComparator.compare(run(1, List.of(element("SIGNAL", a)), Map.of()),
                run(2, List.of(element("SIGNAL", b)), Map.of()), tolerance);
    }

    @Test
    void equalWithinTheTolerance() {
        Comparison same = compare(List.of(0.5, 1, "NaN"), List.of(0.5 + 1e-10, 1.0, "NaN"), 1e-9);
        assertTrue(same.equal());
        assertEquals(List.of(), same.changed(), "another id, but the same data");
        assertFalse(compare(List.of(0.5), List.of(0.6), 0.05).equal());
        assertTrue(compare(List.of(0.5), List.of(0.75), 0.25).equal(), "the tolerance itself still counts as equal");
        assertFalse(compare(List.of("NaN"), List.of(0.5), 10).equal());
        assertThrows(IllegalArgumentException.class, () -> compare(1, 1, -1));
        assertThrows(IllegalArgumentException.class, () -> compare(1, 1, Double.NaN));
    }

    @Test
    void whereTheyDiffer() {
        SavedRun a = run(1, List.of(element("VECTOR", List.of(1.0, 2.0, 3.0)),
                element("COMPLEX_VECTOR", Map.of("re", List.of(1.0), "im", List.of(0.0)))), Map.of("mse", 1.0));
        SavedRun b = run(2, List.of(element("SIGNAL", List.of(1.0, 2.5)),
                element("COMPLEX_VECTOR", Map.of("re", List.of(1.0), "im", "none")), element("SCALAR", 7)),
                Map.of("mse", 1.5, "r2", 0.9));
        Comparison result = ScenarioComparator.compare(a, b, 0);
        assertEquals(List.of(new Difference("outputs", 2, 3, 1.0),
                new Difference("outputs[0].type", "VECTOR", "SIGNAL", null),
                new Difference("outputs[0].value[1]", 2.0, 2.5, 0.5),
                new Difference("outputs[0].value[2]", 3.0, null, null),
                new Difference("outputs[1].value.im", "list of 1", "none", null),
                new Difference("metrics.mse", 1.0, 1.5, 0.5),
                new Difference("metrics.r2", null, 0.9, null)), result.differences());
        assertEquals(7, result.differenceCount());
        assertEquals(Map.of("path", "metrics.r2", "b", 0.9),
                ((List<?>) result.toMap().get("differences")).get(6));
    }

    @Test
    void onlyTheFirstAreListed() {
        Comparison many = compare(Collections.nCopies(5000, 1.0), Collections.nCopies(5000, 2.0), 0);
        assertEquals(5000, many.differenceCount());
        assertEquals(Comparison.MAX_DIFFERENCES, many.differences().size());
    }

    @Test
    void whatChangedBefore() {
        SavedRun a = run(1, "norm", Map.of("k", 3), "ab", List.of(), Map.of());
        assertEquals(List.of(), ScenarioComparator.compare(a, run(2, "norm", Map.of("k", 3.0), "ab", List.of(), Map.of()), 0)
                .changed());
        Comparison all = ScenarioComparator.compare(a, run(2, "mean", Map.of("k", 4), "cd", null, Map.of()), 10);
        assertEquals(List.of("program", "config", "data"), all.changed(), "here the tolerance does not count");
        assertTrue(all.equal());
    }
}
