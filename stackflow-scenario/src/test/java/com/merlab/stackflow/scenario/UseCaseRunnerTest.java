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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.scenario.UseCaseRunner.Failure;
import com.merlab.stackflow.scenario.UseCaseRunner.Result;
import com.merlab.stackflow.scenario.UseCaseRunner.StepException;
import com.merlab.stackflow.scenario.UseCaseStep.Kind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link UseCaseRunner} (GSM11.2) with an engine that only counts: a scenario gives its id, an operation the sum. */
class UseCaseRunnerTest {

    private final List<String> log = new ArrayList<>();
    private final List<Result> results = new ArrayList<>();
    private int stopAfter = Integer.MAX_VALUE;

    private final class Engine implements UseCaseRunner.Engine {

        @Override
        public Result scenario(UseCaseStep step) {
            if (step.id() == 99) {
                throw new StepException("CONFLICT", "not ready", 17L);
            }
            return result(List.of(StackElement.scalar(step.id())), step.id() + 10);
        }

        @Override
        public Result project(int index, UseCaseStep step, List<StackElement> stack) {
            List<StackElement> more = new ArrayList<>(stack);
            more.add(StackElement.scalar(index));
            return result(more, null);
        }

        @Override
        public Result operation(UseCaseStep step, List<StackElement> stack) {
            switch (step.operation()) {
                case "conflict" -> throw new ConflictException("too few");
                case "bug" -> throw new IllegalStateException("secret");
                default -> log.add(step.operation() + " " + stack.stream()
                        .map(one -> one.value()).toList());
            }
            return result(stack, null);
        }

        private Result result(List<StackElement> stack, Long run) {
            return new Result(stack, Map.of("depth", (double) stack.size()), List.of(), run, null);
        }

        @Override
        public boolean isStopped() {
            return results.size() >= stopAfter;
        }
    }

    private final class Listener implements UseCaseRunner.Listener {

        @Override
        public void started(int index, UseCaseStep step) {
            log.add(index + " started");
        }

        @Override
        public void completed(int index, UseCaseStep step, Result result) {
            results.add(result);
        }

        @Override
        public void failed(int index, UseCaseStep step, Failure failure, Long scenarioRunId) {
            log.add(index + " " + failure + " " + scenarioRunId);
        }
    }

    private Failure run(UseCaseStep... steps) {
        return new UseCaseRunner(new Engine(), new Listener()).run(List.of(steps));
    }

    private static UseCaseStep scenario(String name, long id) {
        return new UseCaseStep(name, Kind.SCENARIO, id, null, null, null, null);
    }

    private static UseCaseStep step(String name, Kind kind, String operation, String... input) {
        return new UseCaseStep(name, kind, null, null, List.of(input), operation, null);
    }

    /** The first input lies at the bottom, and a project hands on everything that it has. */
    @Test
    void theResultsGoOnTheStack() {
        assertNull(run(scenario("fast", 6), scenario("slow", 7), step("both", Kind.PROJECT, null, "slow", "fast"),
                step("sum", Kind.RPN, "+", "fast", "both"), step("again", Kind.RPN, "norm", "fast")));
        assertEquals(List.of("0 started", "1 started", "2 started", "3 started", "+ [6.0, 7.0, 6.0, 2.0]", "4 started",
                "norm [6.0]"), log);
        assertEquals(16L, results.get(0).scenarioRunId());
    }

    @Test
    void aDifferenceIsNoFailure() {
        assertNull(run(scenario("a", 6), scenario("b", 7), step("strict", Kind.COMPARE, null, "a", "b"),
                new UseCaseStep("loose", Kind.COMPARE, null, null, List.of("a", "b"), null, Map.of("tolerance", 1)),
                step("end", Kind.RPN, "norm", "a")));
        Comparison strict = results.get(2).comparison();
        assertFalse(strict.equal());
        assertEquals("outputs[0].value", strict.differences().get(0).path());
        assertEquals(1, strict.differences().get(0).delta());
        assertEquals(1e-9, strict.tolerance());
        assertTrue(results.get(3).comparison().equal());
        assertEquals(5, results.size());
    }

    @Test
    void theFirstFailureStopsIt() {
        assertEquals(new Failure("CONFLICT", "Step b: not ready"), run(scenario("a", 6), scenario("b", 99),
                scenario("c", 7)));
        assertEquals(List.of("0 started", "1 started", "1 Failure[code=CONFLICT, message=not ready] 17"), log);
        assertEquals(1, results.size(), "what was calculated before stays");
        assertEquals(new Failure("CONFLICT", "Step a: too few"), run(step("a", Kind.RPN, "conflict")));
        Failure bug = run(step("a", Kind.RPN, "bug"));
        assertEquals("INTERNAL_ERROR", bug.code());
        assertFalse(bug.message().contains("secret"));
    }

    @Test
    void somebodyStopsIt() {
        stopAfter = 1;
        assertNull(run(scenario("a", 6), scenario("b", 7)));
        assertEquals(List.of("0 started"), log);
    }
}
