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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineValidator;
import com.merlab.stackflow.scenario.UseCaseStep.Kind;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link UseCaseCheck} (GSM10.2): which steps are correct. {@code nope} is no operation. */
class UseCaseCheckTest {

    private static final UseCaseStep FAST = stored("fast", Kind.SCENARIO, 6L);
    private static final UseCaseStep SLOW = stored("slow", Kind.SCENARIO, 7L);

    private final PipelineExecutor executor = mock(PipelineExecutor.class);
    private final PipelineValidator validator = mock(PipelineValidator.class);
    private final UseCaseCheck check = new UseCaseCheck(validator, executor);

    UseCaseCheckTest() {
        doAnswer(call -> {
            if (call.getArgument(0, PipelineDefinition.class).steps().get(0).operation().equals("nope")) {
                throw new ValidationFailedException("no", List.of(new ErrorDetail("steps[0].operation", "no nope")));
            }
            return null;
        }).when(validator).check(any());
    }

    private static UseCaseStep stored(String name, Kind kind, Long id, String... input) {
        return new UseCaseStep(name, kind, id, null, List.of(input), null, null);
    }

    private static UseCaseStep own(String name, Kind kind, String operation, String... input) {
        return new UseCaseStep(name, kind, null, null, List.of(input), operation, null);
    }

    private static UseCaseStep compare(Object tolerance, String... input) {
        return new UseCaseStep("same", Kind.COMPARE, null, null, List.of(input), null, Map.of("tolerance", tolerance));
    }

    private static UseCaseContent content(String output, UseCaseStep... steps) {
        return new UseCaseContent("Two averages", null, List.of(), List.of(), Map.of(), List.of(steps), output);
    }

    /** The fields that are wrong. */
    private List<String> wrong(String output, UseCaseStep... steps) {
        return assertThrows(ValidationFailedException.class, () -> check.validate(content(output, steps))).details()
                .stream().map(ErrorDetail::field).toList();
    }

    @Test
    void theExampleOfTheDesignIsCorrect() {
        assertDoesNotThrow(() -> check.validate(content("difference", FAST, SLOW,
                own("difference", Kind.RPN, "-", "fast", "slow"), compare(0.001, "fast", "slow"),
                stored("spectrum", Kind.PROJECT, 4L, "difference"), own("kept", Kind.SAVE, "signal:x", "spectrum"))));
        assertDoesNotThrow(() -> check.validate(content(null)), "a draft has no steps");
    }

    @Test
    void namesAndOrder() {
        assertEquals(List.of("steps[1].name"), wrong(null, FAST, stored("fast", Kind.SCENARIO, 7L)));
        assertEquals(List.of("steps[0].input"), wrong(null, own("a", Kind.RPN, "norm", "fast"), FAST), "only earlier");
        assertEquals(List.of("steps[0].input"), wrong(null, own("a", Kind.RPN, "norm", "a")), "not itself");
        assertEquals(List.of("output"), wrong("gone", FAST));
        assertEquals(List.of("steps[3].input"),
                wrong(null, FAST, SLOW, compare(0, "fast", "slow"), own("a", Kind.RPN, "norm", "same")));
    }

    @Test
    void everyKindHasItsFields() {
        assertEquals(List.of("steps[0].id"), wrong(null, stored("a", Kind.SCENARIO, null)));
        assertEquals(List.of("steps[0].id"), wrong(null, stored("a", Kind.PROJECT, null)));
        assertEquals(List.of("steps[1].input"), wrong(null, FAST, stored("a", Kind.SCENARIO, 7L, "fast")));
        assertEquals(List.of("steps[0].pipelineVersion", "steps[0].params", "steps[0].operation"),
                wrong(null, new UseCaseStep("a", Kind.SCENARIO, 6L, 1, null, "norm", Map.of("k", 3))));
        assertEquals(List.of("steps[0].id", "steps[0].operation"),
                wrong(null, new UseCaseStep("a", Kind.RPN, 6L, null, null, null, null)));
        assertEquals(List.of("steps[1].operation"), wrong(null, FAST, own("a", Kind.RPN, "nope", "fast")));
    }

    @Test
    void aComparisonTakesTwo() {
        assertEquals(List.of("steps[1].input"), wrong(null, FAST, compare(0, "fast")));
        for (Object tolerance : Arrays.asList("a", -1, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals(List.of("steps[2].params.tolerance"), wrong(null, FAST, SLOW, compare(tolerance, "fast", "slow")));
        }
        assertEquals(List.of("steps[2].params.limit"), wrong(null, FAST, SLOW, new UseCaseStep("a", Kind.COMPARE, null,
                null, List.of("fast", "slow"), null, Map.of("limit", 1))));
    }

    @Test
    void aWrongConfigurationIsRefused() {
        doThrow(new ValidationFailedException("no", List.of(new ErrorDetail("config.mean", "taken")))).when(executor)
                .validate(any());
        assertEquals(List.of("config.mean"), wrong(null, FAST));
    }
}
