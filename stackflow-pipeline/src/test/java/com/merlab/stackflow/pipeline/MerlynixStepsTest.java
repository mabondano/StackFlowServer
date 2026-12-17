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

import com.merlab.stackflow.adapter.merlynix.MerlynixAdapter;
import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.merlynix.ProgramAlert;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.rpn.StackSession;
import com.merlab.stackflow.storage.dao.MerlynixProgramDao;
import com.merlab.stackflow.storage.entity.MerlynixPrograms;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link MerlynixSteps} (N2.2) with the real language and a MerLabCore that only knows {@code sum} and {@code save}. */
class MerlynixStepsTest {

    private static final String ARIMA = "Arima";
    private static final StackElement PRICE = StackElement.signal(List.of(1.0, 2.0, 6.0));

    private final StackSession stack = new StackSession("test", 10, 100);
    private final List<String> events = new ArrayList<>();
    private MLCoreService mlCore;
    private PipelineValidator validator;
    private ProgramCheck check;
    private PipelineRunner runner;
    private final MerlynixProgramDao programs = mock(MerlynixProgramDao.class);
    private MerlynixSteps merlynix;
    private boolean stopped;

    @BeforeEach
    void setUp() {
        MerLabCorePort merLabCore = mock(MerLabCorePort.class);
        when(merLabCore.listRpnOperations()).thenReturn(List.of(operation("sum"), operation("save")));
        when(merLabCore.evaluate(any(), any(), any(), any())).thenAnswer(call -> evaluate(call.getArgument(0),
                call.getArgument(2), call.getArgument(3)));
        mlCore = mock(MLCoreService.class);
        when(mlCore.algorithm(any())).thenThrow(new NotFoundException("no"));
        CatalogEntry arima = mock(CatalogEntry.class);
        when(arima.kind()).thenReturn(CatalogEntry.Kind.ALGORITHM);
        when(arima.executable()).thenReturn(true);
        org.mockito.Mockito.doReturn(arima).when(mlCore).algorithm(ARIMA);
        when(mlCore.shape(ARIMA)).thenReturn(Optional.of(new AlgorithmShape(
                List.of(new AlgorithmShape.Call("new", List.of(new AlgorithmShape.Input("lags", "integer")))),
                List.of(new AlgorithmShape.Call("fit", List.of(new AlgorithmShape.Input("series", "signal"))),
                        new AlgorithmShape.Call("forecast", List.of(new AlgorithmShape.Input("horizon", "integer")))))));
        when(mlCore.runAlgorithm(any())).thenReturn(new AlgorithmOutcome(
                List.of(new AlgorithmOutcome.ActionResult("forecast", List.of(7.0, 8.0), null)),
                Map.of("phi", 0.5)));
        merlynix = new MerlynixSteps(new MerlynixAdapter(), merLabCore, mlCore, programs);
        validator = new PipelineValidator(merLabCore::listRpnOperations, mlCore, merlynix);
        check = new ProgramCheck(merLabCore::listRpnOperations, merlynix);
        runner = new PipelineRunner(merLabCore, mlCore, merlynix);
    }

    private static OperationDescriptor operation(String token) {
        return new OperationDescriptor(token, token, "Test", 1, null, null, OperationSource.MERLABCORE_RPN, false);
    }

    @SuppressWarnings("unchecked")
    private static RpnResult evaluate(List<String> words, Map<String, StackElement> values,
            Function<StackElement, String> save) {
        StackElement value = values.get(words.get(0));
        return words.contains("save") ? new RpnResult(List.of(value), List.of(), List.of(save.apply(value)))
                : new RpnResult(List.of(StackElement.scalar(((List<Double>) value.value()).stream()
                        .mapToDouble(Double::doubleValue).sum())), List.of());
    }

    private static PipelineDefinition program(String lines) {
        return new PipelineDefinition(List.of(step("pipeline p\ninput: x\n" + lines + "\nend")));
    }

    private static PipelineStep step(String code) {
        return new PipelineStep(StepKind.MERLYNIX, "p", Map.of("code", code));
    }

    private PipelineOutcome run(String lines, Map<String, Object> config) {
        stack.push(List.of(StackElement.scalar(1), PRICE));
        return runner.run(program(lines), stack, config, new StepStorage() {
            @Override
            public StackElement load(String ref) {
                throw new IllegalStateException();
            }

            @Override
            public String save(StackElement element, String target) {
                return "signal:41";
            }

            @Override
            public StackElement predict(long model, StackElement input) {
                return StackElement.text("model " + model + " " + input.type());
            }

            @Override
            public <T> T together(Supplier<T> work) {
                return work.get();
            }
        }, new StepListener() {
            @Override
            public void started(int index, PipelineStep step) {
                events.add("started");
            }

            @Override
            public void completed(int index, PipelineStep step, List<StackElement> now, List<String> saved) {
                events.add("completed " + saved);
            }

            @Override
            public void failed(int index, PipelineStep step, String message) {
                events.add("failed " + message);
            }

            @Override
            public void alert(int index, ProgramAlert alert) {
                events.add("alert " + alert.message());
            }

            @Override
            public boolean isStopped() {
                return stopped;
            }
        });
    }

    private String problem(PipelineDefinition program) {
        ValidationFailedException e = assertThrows(ValidationFailedException.class, () -> validator.check(program));
        return e.details().get(0).field() + " " + e.details().get(0).message();
    }

    @Test
    void theInputLeavesTheStackAndTheOutputComes() {
        PipelineOutcome outcome = run("param n = 5\noutput: sum(x), n", Map.of("n", 3));

        assertEquals(List.of(StackElement.scalar(1), StackElement.scalar(9), StackElement.scalar(3)), outcome.stack());
        assertEquals(List.of("started", "completed []"), events);
    }

    @Test
    void alertsAndSavedSignals() {
        PipelineOutcome outcome = run("y = save(x)\nalert BUY \"now\" when sum(x) > 8\nalert SELL when false", Map.of());

        assertEquals(List.of(new ProgramAlert("p", "BUY", "now")), outcome.alerts());
        assertEquals(List.of("signal:41"), outcome.saved());
        assertEquals(List.of("started", "alert now", "completed [signal:41]"), events);
    }

    @Test
    void algorithms() {
        PipelineOutcome outcome = run("model m = \"Arima\"\noutput: m.new(lags: 2).fit(series: x).forecast(horizon: 2),"
                + " m.fit(series: x).read(output: \"state.phi\")", Map.of());

        assertEquals(List.of(StackElement.scalar(1), StackElement.vector(List.of(7.0, 8.0)), StackElement.scalar(0.5)),
                outcome.stack());
        assertEquals(Map.of("phi", 0.5), outcome.metrics());
        verify(mlCore).runAlgorithm(new AlgorithmRun(ARIMA, "new", Map.of("lags", 2), List.of(
                AlgorithmRun.Action.of("fit", Map.of("series", PRICE.value())),
                AlgorithmRun.Action.of("forecast", Map.of("horizon", 2)))));
    }

    @Test
    void savedModels() {
        assertEquals(StackElement.text("model 4 VECTOR"),
                run("model m = \"model:4\"\noutput: m.predict(inputs: x)", Map.of()).stack().get(1));
        assertEquals("steps[0].params.code line 4, column 9: a saved model only has predict(inputs: ...)",
                problem(program("model m = \"model:4\"\noutput: m.fit(inputs: x)")));
    }

    @Test
    void problemsAreTold() {
        assertEquals("steps[0].params.code line 3, column 9: there is no operation or function nothing",
                problem(program("output: nothing(x)")));
        assertTrue(problem(program("model m = \"none\"")).contains("there is no algorithm none"));
        assertTrue(problem(program("model m = \"Arima\"\noutput: m.jump()"))
                .endsWith("there is no action jump; possible: fit, forecast"));
        assertTrue(problem(program("model m = \"Arima\"\noutput: m.fit(data: x)")).endsWith("fit takes (series)"));
        assertTrue(problem(program("model m = \"Arima\"\noutput: m.read(x: 1)")).contains("read needs output"));
        assertTrue(problem(new PipelineDefinition(List.of(step("function f(a)\nreturn a\nend"))))
                .contains("only functions"));
        assertEquals("steps[0].params.code a step MERLYNIX needs the text of a program here, or program:3 in operation",
                problem(new PipelineDefinition(List.of(PipelineStep.of(StepKind.MERLYNIX, "p")))));
        assertTrue(problem(new PipelineDefinition(List.of(new PipelineStep(StepKind.MERLYNIX, "p",
                Map.of("code", "pipeline p\nend", "n", 5))))).startsWith("steps[0].params.n unknown"));
    }

    @Test
    void aSavedProgramIsCopied() {
        MerlynixPrograms saved = new MerlynixPrograms(1L, Instant.EPOCH);
        saved.fill("half", null, "pipeline half\nend", "{}", Instant.EPOCH);
        when(programs.findById(3)).thenReturn(saved);
        PipelineStep own = step("pipeline own\nend");

        assertEquals(List.of(new PipelineStep(StepKind.MERLYNIX, "program:3", Map.of("code", "pipeline half\nend")), own),
                merlynix.fill(new PipelineDefinition(List.of(PipelineStep.of(StepKind.MERLYNIX, "program:3"), own)))
                        .steps());
        assertEquals("steps[0].operation there is no program:4; GET /merlynix/programs lists them",
                problem(merlynix.fill(new PipelineDefinition(List.of(PipelineStep.of(StepKind.MERLYNIX, "program:4"))))));
    }

    @Test
    void saysWhatIsMissing() {
        PipelineDefinition program = program("param n\nparam k = 1");

        assertEquals(List.of("config.n", "data"), check.missing(program, Set.of(), 0));
        assertEquals(List.of(), check.missing(program, Set.of("n"), 1));
    }

    @Test
    void failsWithStepAndLine() {
        StepFailedException e = assertThrows(StepFailedException.class, () -> run("output: x > 5", Map.of()));
        assertEquals("steps[0] p: line 3: x must be a number, not a SIGNAL of 3 values; use last(...) or mean(...)",
                e.getMessage());
        assertEquals(2, events.size());
    }

    @Test
    void notInParts() {
        assertThrows(ValidationFailedException.class, () -> BatchCheck.check(program("output: x")));
    }

    @Test
    void stopping() {
        stopped = true;
        assertEquals(List.of(), run("output: 5", Map.of()).alerts());
        assertEquals(2, stack.depth());
    }
}
