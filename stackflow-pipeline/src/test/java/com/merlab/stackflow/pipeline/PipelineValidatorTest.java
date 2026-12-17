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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link PipelineValidator} (GSM2.1) with the programs of DISENO_GSM §2. */
class PipelineValidatorTest {

    private static final String K_MEANS = "com.merlab.signals.ml.KMeansProcessor2";

    private MLCoreService mlCore;
    private PipelineValidator validator;

    @BeforeEach
    void setUp() {
        mlCore = mock(MLCoreService.class);
        when(mlCore.algorithm(any())).thenThrow(new NotFoundException("no"));
        CatalogEntry kMeans = entry(CatalogEntry.Kind.ALGORITHM, true);
        doReturn(kMeans).when(mlCore).algorithm(K_MEANS);
        when(mlCore.shape(K_MEANS)).thenReturn(Optional.of(new AlgorithmShape(
                List.of(new AlgorithmShape.Call("new", List.of())),
                List.of(new AlgorithmShape.Call("fit", List.of()), new AlgorithmShape.Call("predict", List.of())))));
        List<OperationDescriptor> operations = Stream.of("norm", "lpf", "fft", "movavg", "+")
                .map(token -> new OperationDescriptor(token, token, "Filter", 1, null, null,
                        OperationSource.MERLABCORE_RPN, false)).toList();
        validator = new PipelineValidator(() -> operations, mlCore, null);
    }

    private static CatalogEntry entry(CatalogEntry.Kind kind, boolean executable) {
        CatalogEntry entry = mock(CatalogEntry.class);
        when(entry.kind()).thenReturn(kind);
        when(entry.executable()).thenReturn(executable);
        when(entry.name()).thenReturn("KMeans");
        return entry;
    }

    private void accepts(PipelineStep... steps) {
        assertDoesNotThrow(() -> validator.check(new PipelineDefinition(List.of(steps))));
    }

    private ErrorDetail rejects(PipelineStep step) {
        ValidationFailedException e = assertThrows(ValidationFailedException.class,
                () -> validator.check(new PipelineDefinition(List.of(step))));
        assertEquals(1, e.details().size());
        return e.details().get(0);
    }

    private static PipelineStep algorithm(Map<String, Object> params) {
        return new PipelineStep(StepKind.ALGORITHM, K_MEANS, params);
    }

    private static Map<String, Object> fit(String action, Object inputs) {
        return Map.of("name", action, "data", Map.of("inputs", inputs));
    }

    @Test
    void anEmptyProgramAndTheProgramOfTheDesignAreFine() {
        accepts();
        accepts(PipelineStep.of(StepKind.RPN, "norm"), PipelineStep.of(StepKind.RPN, "cutoff lpf"),
                PipelineStep.of(StepKind.RPN, "3 movavg"), PipelineStep.of(StepKind.RPN, "1 -2.5e3 pad +"),
                PipelineStep.of(StepKind.RPN, "'a title' fft"), PipelineStep.of(StepKind.LOAD, "signal:12"),
                PipelineStep.of(StepKind.SAVE, "signal:my spectrum"), PipelineStep.of(StepKind.SAVE, "dataset"),
                new PipelineStep(StepKind.RPN, "norm", Map.of("alignment", "END")));
    }

    @Test
    void unknownOperationsAndReferencesAreRejected() {
        assertEquals(new ErrorDetail("steps[0].operation", "there is no operation low-pass"),
                rejects(PipelineStep.of(StepKind.RPN, "norm low-pass")));
        assertEquals("steps[0].operation", rejects(PipelineStep.of(StepKind.RPN, "stack norm")).field());
        assertEquals("steps[0].operation", rejects(PipelineStep.of(StepKind.RPN, "'open fft")).field());
        for (String wrong : List.of("signal:0", "model:3", "voice.wav", "signal:")) {
            assertEquals("steps[0].operation", rejects(PipelineStep.of(StepKind.LOAD, wrong)).field(), wrong);
        }
        assertEquals("steps[0].operation", rejects(PipelineStep.of(StepKind.SAVE, "file:x")).field());
    }

    @Test
    void onlyASingleOperationHasOptions() {
        assertEquals("steps[0].params", rejects(new PipelineStep(StepKind.RPN, "3 movavg", Map.of("a", 1))).field());
        assertEquals("steps[0].params", rejects(new PipelineStep(StepKind.LOAD, "signal:1", Map.of("a", 1))).field());
    }

    @Test
    void everyWrongStepIsNamed() {
        ValidationFailedException e = assertThrows(ValidationFailedException.class, () -> validator.check(
                new PipelineDefinition(List.of(PipelineStep.of(StepKind.RPN, "?"), PipelineStep.of(StepKind.RPN, "fft"),
                        PipelineStep.of(StepKind.ALGORITHM, "Nothing")))));
        assertEquals(List.of("steps[0].operation", "steps[2].operation"),
                e.details().stream().map(ErrorDetail::field).toList());
    }

    @Test
    void anAlgorithmWithPlaceholdersIsCheckedByName() {
        accepts(algorithm(Map.of("params", Map.of("k", "$k", "maxIters", 100),
                "actions", List.of(fit("fit", "$stack.inputs")), "output", "state.labels")));
        verify(mlCore, never()).checkAlgorithm(any());
        assertEquals(new ErrorDetail("steps[0].params.actions[0].name", "there is no action train; possible: fit, predict"),
                rejects(algorithm(Map.of("actions", List.of(fit("train", "$stack"))))));
        assertEquals("steps[0].params.create", rejects(algorithm(Map.of("create", "random",
                "params", Map.of("k", "$k")))).field());
        assertEquals("steps[0].params.actions[0].data.inputs",
                rejects(algorithm(Map.of("actions", List.of(fit("fit", "$stack.rows"))))).field());
    }

    @Test
    void anAlgorithmWithAllItsValuesIsCheckedByMerLabCore() {
        accepts(algorithm(Map.of("params", Map.of("k", 3))));
        verify(mlCore).checkAlgorithm(any());
        doThrow(new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("params.k", "too small"))))
                .when(mlCore).checkAlgorithm(any());
        assertEquals(new ErrorDetail("steps[0].params.params.k", "too small"),
                rejects(algorithm(Map.of("params", Map.of("k", 0)))));
    }

    @Test
    void theFieldsOfAnAlgorithmAreChecked() {
        assertEquals(new ErrorDetail("steps[0].params.mode", "unknown field"), rejects(algorithm(Map.of("mode", "sync"))));
        assertEquals("steps[0].params.algorithm", rejects(algorithm(Map.of("algorithm", "x"))).field());
        assertEquals("steps[0].params.output", rejects(algorithm(Map.of("output", 3))).field());
        assertEquals("steps[0].params.actions", rejects(algorithm(Map.of("actions", "fit"))).field());
    }

    @Test
    void whatOnlyHelpsOrDrawsCannotRun() {
        CatalogEntry plotter = entry(CatalogEntry.Kind.COMPONENT, false);
        doReturn(plotter).when(mlCore).algorithm("Plotter");
        assertEquals("steps[0].operation", rejects(PipelineStep.of(StepKind.ALGORITHM, "Plotter")).field());
    }
}
