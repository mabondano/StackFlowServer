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

import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.scenario.UseCaseStep.Kind;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Runs the steps of a use case one after the other (GSM11.2, DA-016). It passes the results on, compares them and stops at
 * the first failure; an {@link Engine} calculates. Plain Java.
 *
 * <p>The whole result of a step goes on the stack of the steps that name it in {@code input}: the first name lies at the
 * bottom. A comparison with differences is no failure.</p>
 */
class UseCaseRunner {

    private static final Logger LOG = Logger.getLogger(UseCaseRunner.class.getName());

    private final Engine engine;
    private final Listener listener;

    UseCaseRunner(Engine engine, Listener listener) {
        this.engine = engine;
        this.listener = listener;
    }

    /** What calculates. All methods throw a {@link StackflowException} or a {@link StepException} if they cannot. */
    interface Engine {

        /** With the data and the configuration of the scenario. */
        Result scenario(UseCaseStep step);

        Result project(int index, UseCaseStep step, List<StackElement> stack);

        /** {@code RPN}, {@code ALGORITHM} and {@code SAVE}. */
        Result operation(UseCaseStep step, List<StackElement> stack);

        /** Whether somebody wants it to end; then the last result may not be complete. */
        boolean isStopped();
    }

    /** Hears about every step. */
    interface Listener {

        void started(int index, UseCaseStep step);

        void completed(int index, UseCaseStep step, Result result);

        /** @param scenarioRunId the run in the history of the scenario; {@code null} without one */
        void failed(int index, UseCaseStep step, Failure failure, Long scenarioRunId);
    }

    /**
     * What came out of a step.
     *
     * @param stack         bottom first; empty for a comparison
     * @param saved         references of what it has stored
     * @param scenarioRunId the run in the history of the scenario; otherwise {@code null}
     * @param comparison    only of a comparison
     */
    record Result(List<StackElement> stack, Map<String, Double> metrics, List<String> saved, Long scenarioRunId,
            Comparison comparison) {
    }

    /** Why the use case has stopped. */
    record Failure(String code, String message) {
    }

    /** A step that could not be done, with the code that a direct call would have had. */
    static final class StepException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        private final String code;
        private final Long scenarioRunId;

        StepException(String code, String message, Long scenarioRunId) {
            super(message);
            this.code = code;
            this.scenarioRunId = scenarioRunId;
        }
    }

    /** @return {@code null} if every step was done, or if it was stopped from outside */
    Failure run(List<UseCaseStep> steps) {
        Map<String, Result> results = new HashMap<>();
        for (int i = 0; i < steps.size() && !engine.isStopped(); i++) {
            UseCaseStep step = steps.get(i);
            listener.started(i, step);
            Result result;
            try {
                result = calculate(i, step, results);
            } catch (StepException e) {
                return failed(i, step, e.code, e.getMessage(), e.scenarioRunId);
            } catch (StackflowException e) {
                return failed(i, step, e.code().name(), e.getMessage(), null);
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, "Unexpected error in the step " + step.name() + " of a use case", e);
                return failed(i, step, ErrorCode.INTERNAL_ERROR.name(),
                        "Unexpected error. Quote the job to find the cause in the server log.", null);
            }
            if (engine.isStopped()) {
                return null;
            }
            results.put(step.name(), result);
            listener.completed(i, step, result);
        }
        return null;
    }

    private Failure failed(int index, UseCaseStep step, String code, String message, Long scenarioRunId) {
        listener.failed(index, step, new Failure(code, message), scenarioRunId);
        return new Failure(code, "Step " + step.name() + ": " + message);
    }

    private Result calculate(int index, UseCaseStep step, Map<String, Result> results) {
        List<Result> input = step.input().stream().map(results::get).toList();
        if (step.kind() == Kind.SCENARIO) {
            return engine.scenario(step);
        }
        if (step.kind() == Kind.COMPARE) {
            return new Result(List.of(), Map.of(), List.of(), null, compare(input.get(0), input.get(1), step));
        }
        List<StackElement> stack = new ArrayList<>();
        input.forEach(one -> stack.addAll(one.stack()));
        return step.kind() == Kind.PROJECT ? engine.project(index, step, stack) : engine.operation(step, stack);
    }

    private static Comparison compare(Result a, Result b, UseCaseStep step) {
        Object tolerance = step.params().get(UseCaseStep.TOLERANCE);
        return ScenarioComparator.compare(json(a.stack()), a.metrics(), json(b.stack()), b.metrics(),
                tolerance == null ? Comparison.DEFAULT_TOLERANCE : ((Number) tolerance).doubleValue());
    }

    /** As it is stored, so that a comparison means the same as the one of two stored runs. */
    static List<Map<String, Object>> json(List<StackElement> stack) {
        return DataManagerServiceBean.list(DataManagerServiceBean.write(
                stack.stream().map(PipelineRunRequest::toMap).toList()));
    }
}
