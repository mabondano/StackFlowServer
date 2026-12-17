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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome.ActionResult;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.rpn.StackSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** {@link PipelineRunner} (GSM3.1) with a small calculator in the place of MerLabCore. */
class PipelineRunnerTest {

    private static final String K_MEANS = "com.merlab.signals.ml.KMeansProcessor2";
    private static final StackElement DATA = new StackElement(ElementType.DATASET, null,
            Map.of("inputs", List.of(List.of(1, 2), List.of(8, 9)), "targets", List.of(List.of(0), List.of(1))), null);

    private final StackSession stack = new StackSession("test", 4, 100);
    private final List<String> events = new ArrayList<>();
    private final List<String> stored = new ArrayList<>();
    private MLCoreService mlCore;
    private PipelineRunner runner;
    private int stopAfter = Integer.MAX_VALUE;

    @BeforeEach
    void setUp() {
        MerLabCorePort merLabCore = mock(MerLabCorePort.class);
        when(merLabCore.listRpnOperations()).thenReturn(List.of(operation("scale", 2), operation("save", 1)));
        when(merLabCore.evaluate(any(), any(), any(), any())).thenAnswer(call -> evaluate(call.getArgument(0),
                call.getArgument(1), call.getArgument(2), call.getArgument(3)));
        when(merLabCore.applyRpn(any(), any(), any(), any())).thenAnswer(call ->
                List.of(StackElement.text(call.getArgument(0) + " " + call.getArgument(2))));
        mlCore = mock(MLCoreService.class);
        runner = new PipelineRunner(merLabCore, mlCore, null);
    }

    private static OperationDescriptor operation(String token, int arity) {
        return new OperationDescriptor(token, token, "Test", arity, null, null, OperationSource.MERLABCORE_RPN, false);
    }

    /** {@code scale} multiplies a signal with a number, {@code save} stores it. */
    @SuppressWarnings("unchecked")
    private static RpnResult evaluate(List<String> tokens, List<StackElement> inputs,
            Map<String, StackElement> variables, Function<StackElement, String> save) {
        List<StackElement> stack = new ArrayList<>(inputs);
        List<String> saved = new ArrayList<>();
        for (String token : tokens) {
            if (token.equals("scale")) {
                if (stack.size() < 2) {
                    throw new ValidationFailedException("Request is invalid",
                            List.of(new ErrorDetail("expression", "scale: needs 2 elements")));
                }
                double factor = (Double) stack.remove(stack.size() - 1).value();
                List<Double> samples = (List<Double>) stack.remove(stack.size() - 1).value();
                stack.add(StackElement.signal(samples.stream().map(sample -> sample * factor).toList()));
            } else if (token.equals("save")) {
                saved.add(save.apply(stack.get(stack.size() - 1)));
            } else if (variables.containsKey(token)) {
                stack.add(variables.get(token));
            } else {
                stack.add(StackElement.scalar(Double.parseDouble(token)));
            }
        }
        return new RpnResult(stack, List.of(), saved);
    }

    private PipelineOutcome run(Map<String, Object> config, PipelineStep... steps) {
        return runner.run(new PipelineDefinition(List.of(steps)), stack, config, new StepStorage() {
            @Override
            public StackElement load(String ref) {
                return StackElement.signal(List.of(1.0, 2.0));
            }

            @Override
            public String save(StackElement element, String target) {
                stored.add(target + "=" + element.value());
                return "signal:" + (40 + stored.size());
            }

            @Override
            public <T> T together(Supplier<T> work) {
                events.add("together");
                return work.get();
            }
        }, new StepListener() {
            @Override
            public void started(int index, PipelineStep step) {
                events.add(index + " started");
            }

            @Override
            public void completed(int index, PipelineStep step, List<StackElement> now, List<String> saved) {
                events.add(index + " completed " + now.size() + " " + saved);
            }

            @Override
            public void failed(int index, PipelineStep step, String message) {
                events.add(index + " failed " + message);
            }

            @Override
            public boolean isStopped() {
                return stopAfter-- <= 0;
            }
        });
    }

    private static PipelineStep kMeans(Map<String, Object> params) {
        return new PipelineStep(StepKind.ALGORITHM, K_MEANS, params);
    }

    private void answers(AlgorithmOutcome outcome) {
        when(mlCore.runAlgorithm(any())).thenReturn(outcome);
    }

    @Test
    void theStackGoesFromStepToStep() {
        PipelineOutcome outcome = run(Map.of("factor", 3), PipelineStep.of(StepKind.LOAD, "signal:12"),
                PipelineStep.of(StepKind.RPN, "factor scale"), PipelineStep.of(StepKind.SAVE, "signal:louder"),
                PipelineStep.of(StepKind.RPN, "2 scale save"));
        assertEquals(List.of(StackElement.signal(List.of(6.0, 12.0))), outcome.stack());
        assertEquals(List.of("signal:41", "signal:42"), outcome.saved());
        assertEquals(List.of("signal:louder=[3.0, 6.0]", "null=[6.0, 12.0]"), stored);
        assertEquals(List.of("0 started", "0 completed 1 []", "1 started", "1 completed 1 []", "2 started",
                "2 completed 1 [signal:41]", "3 started", "together", "3 completed 1 [signal:42]"), events);
    }

    @Test
    void anOperationTakesItsOptions() {
        stack.push(List.of(StackElement.scalar(1)));
        assertEquals(List.of(StackElement.text("scale {alignment=END}")),
                run(Map.of(), new PipelineStep(StepKind.RPN, "scale", Map.of("alignment", "END"))).stack());
    }

    @Test
    void anAlgorithmGetsTheConfigurationAndTheTop() {
        answers(new AlgorithmOutcome(List.of(new ActionResult("fit", null, null)),
                Map.of("labels", List.of(0, 1), "inertia", 0.5, "name", "x")));
        stack.push(List.of(StackElement.scalar(7), DATA));
        PipelineOutcome outcome = run(Map.of("k", 2), kMeans(Map.of("params", Map.of("k", "$k", "seed", 42), "actions",
                List.of(Map.of("name", "fit", "data", Map.of("inputs", "$stack.inputs"))), "output", "state.labels")));
        ArgumentCaptor<AlgorithmRun> sent = ArgumentCaptor.forClass(AlgorithmRun.class);
        verify(mlCore).runAlgorithm(sent.capture());
        assertEquals(Map.of("k", 2, "seed", 42), sent.getValue().params());
        assertEquals(Map.of("inputs", List.of(List.of(1.0, 2.0), List.of(8.0, 9.0))),
                sent.getValue().actions().get(0).data());
        assertEquals(List.of(StackElement.scalar(7), StackElement.vector(List.of(0.0, 1.0))), outcome.stack());
        assertEquals(Map.of("inertia", 0.5), outcome.metrics());
    }

    @Test
    void withoutOutputTheLastValueCounts() {
        answers(new AlgorithmOutcome(List.of(new ActionResult("predict", List.of(List.of(1, 2)), null),
                new ActionResult("train", null, null)), Map.of(), List.of(StackElement.signal(List.of(1.0)))));
        stack.push(List.of(StackElement.scalar(7)));
        PipelineOutcome outcome = run(Map.of(), kMeans(Map.of()));
        assertEquals(2, outcome.stack().size(), "it did not use the stack, so the 7 stays");
        assertEquals(Map.of("inputs", List.of(List.of(1.0, 2.0)), "targets", List.of(List.of())),
                outcome.stack().get(1).value());
        assertEquals(List.of("signal:41"), outcome.saved());
    }

    @Test
    void withoutAResultTheStackStays() {
        answers(new AlgorithmOutcome(List.of(new ActionResult("fit", null, null)), Map.of()));
        stack.push(List.of(DATA));
        assertEquals(List.of(DATA), run(Map.of(), kMeans(Map.of("params", Map.of("data", "$stack")))).stack());
    }

    private String failure(ErrorCode code, Map<String, Object> config, PipelineStep... steps) {
        StepFailedException e = assertThrows(StepFailedException.class, () -> run(config, steps));
        assertEquals(code, e.code());
        assertTrue(events.get(events.size() - 1).contains(" failed "));
        return e.getMessage();
    }

    @Test
    void aMistakeNamesItsStep() {
        answers(new AlgorithmOutcome(List.of(new ActionResult("fit", Map.of("a", 1), null)),
                Map.of("labels", List.of(1))));
        PipelineStep gain = PipelineStep.of(StepKind.RPN, "gain scale");
        assertEquals("steps[0] scale: scale: needs 2 elements",
                failure(ErrorCode.VALIDATION_FAILED, Map.of(), PipelineStep.of(StepKind.RPN, "scale")));
        assertEquals("steps[1] gain scale: config has no gain",
                failure(ErrorCode.CONFLICT, Map.of(), PipelineStep.of(StepKind.RPN, "1"), gain));
        assertTrue(failure(ErrorCode.CONFLICT, Map.of("gain", List.of("a")), gain)
                .contains("config.gain cannot go on the stack: expected a list of numbers"));
        assertTrue(failure(ErrorCode.CONFLICT, Map.of(), kMeans(Map.of("output", "state.label")))
                .endsWith("output state.label does not exist; state has [labels]"));
        assertTrue(failure(ErrorCode.CONFLICT, Map.of(), kMeans(Map.of())).contains("choose another one with output"));
        assertTrue(failure(ErrorCode.CONFLICT, Map.of(), kMeans(Map.of("params", Map.of("a", "$stack.inputs"))))
                .contains("needs a DATASET"));
        stack.replace(List.of());
        assertTrue(failure(ErrorCode.CONFLICT, Map.of(), PipelineStep.of(StepKind.SAVE, "signal")).contains("nothing"));
        assertTrue(failure(ErrorCode.CONFLICT, Map.of(), kMeans(Map.of("params", Map.of("a", "$stack"))))
                .contains("empty"));
    }

    @Test
    void theStackHasItsLimits() {
        PipelineStep one = PipelineStep.of(StepKind.RPN, "1");
        assertTrue(failure(ErrorCode.CONFLICT, Map.of(), one, one, one, one, one).startsWith("steps[4]"));
    }

    @Test
    void itStopsBetweenTwoSteps() {
        stopAfter = 1;
        PipelineStep one = PipelineStep.of(StepKind.RPN, "1");
        assertEquals(1, run(Map.of(), one, one).stack().size());
        assertEquals(List.of("0 started", "0 completed 1 []"), events);
    }
}
