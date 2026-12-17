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
package com.merlab.stackflow.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** {@link ProgramCheck} (GSM3.2), with the table of DISENO_GSM §4. */
class ProgramCheckTest {

    private final ProgramCheck check = new ProgramCheck(
            () -> List.of(operation("fft", 1), operation("+", 2), operation("lpf", 2)), null);

    private static OperationDescriptor operation(String token, int arity) {
        return new OperationDescriptor(token, token, "Test", arity, null, null, OperationSource.MERLABCORE_RPN, false);
    }

    private static PipelineStep rpn(String expression) {
        return PipelineStep.of(StepKind.RPN, expression);
    }

    private static PipelineStep algorithm(Map<String, Object> params) {
        return new PipelineStep(StepKind.ALGORITHM, "K", params);
    }

    private List<String> missing(Set<String> config, int onStack, PipelineStep... steps) {
        return check.missing(new PipelineDefinition(List.of(steps)), config, onStack);
    }

    @Test
    void dataIsOnlyMissingWhenTheProgramNeedsIt() {
        assertEquals(List.of(), missing(Set.of(), 0, algorithm(Map.of("params", Map.of("k", 2)))));
        assertEquals(List.of(), missing(Set.of(), 0, rpn("1 2 +")));
        assertEquals(List.of(), missing(Set.of("x", "y"), 0, rpn("x y +")));
        assertEquals(List.of("data"), missing(Set.of(), 0, rpn("fft")));
        assertEquals(List.of("data"), missing(Set.of(), 0, rpn("pad 1 +")));
        assertEquals(List.of("data"), missing(Set.of(), 1, rpn("+")));
        assertEquals(List.of(), missing(Set.of(), 0, PipelineStep.of(StepKind.LOAD, "signal:1"), rpn("fft"), rpn("+")));
        assertEquals(List.of("data"), missing(Set.of(), 0, PipelineStep.of(StepKind.SAVE, "signal:a")));
        assertEquals(List.of("data"), missing(Set.of(), 0, algorithm(Map.of("a", List.of("$stack.inputs")))));
        assertEquals(List.of(), missing(Set.of(), 1, algorithm(Map.of("a", List.of("$stack.inputs")))));
    }

    @Test
    void everyMissingNameIsTold() {
        assertEquals(List.of("steps"), missing(Set.of(), 1));
        assertEquals(List.of("config.cutoff", "config.k"), missing(Set.of("gain"), 1, rpn("cutoff lpf"), rpn("gain +"),
                algorithm(Map.of("params", Map.of("k", "$k", "text", "$ 5")))));
    }

    @Test
    void namesAndValuesOfTheConfiguration() {
        check.checkConfig(Map.of("cutoff", 0.2, "fast", true, "title", "a", "x", List.of(1, List.of(2))));
        Map<String, Object> wrong = new LinkedHashMap<>();
        wrong.put("fft", 1);
        wrong.put("pad", 1);
        wrong.put("stack", 1);
        wrong.put("a b", 1);
        wrong.put("nothing", null);
        wrong.put("object", Map.of("a", 1));
        wrong.put("list", Arrays.asList(1, null));
        ValidationFailedException e = assertThrows(ValidationFailedException.class, () -> check.checkConfig(wrong));
        assertEquals(wrong.keySet().stream().map(name -> "config." + name).toList(),
                e.details().stream().map(ErrorDetail::field).toList());
    }
}
