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
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.merlynix.ProgramAlert;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import com.merlab.stackflow.pipeline.JobStepEvents;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineOutcome;
import com.merlab.stackflow.pipeline.PipelineRun;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.pipeline.StepListener;
import com.merlab.stackflow.scenario.UseCaseRunner.Failure;
import com.merlab.stackflow.scenario.UseCaseRunner.Result;
import com.merlab.stackflow.storage.dao.UserDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * {@code ML_USE_CASE} (GSM11.3, DA-016): runs the steps of one use case. Payload: {@link UseCaseRunOrder}. Who may run what
 * is checked here again, with the roles of today from the database. Every step is stored as soon as it is done.
 *
 * <p>Result: {@code {"useCaseId":2,"runId":9,"status":"COMPLETED"}}. If a step fails, the job fails with its reason.</p>
 */
@ApplicationScoped
public class UseCaseJobHandler implements JobHandler {

    private final UseCaseRunService runs;
    private final PipelineExecutor executor;
    private final ScenarioRunner scenarios;

    @Inject
    public UseCaseJobHandler(UseCaseRunService runs, ScenarioRunService scenarioRuns, PipelineExecutor executor,
            UserDao users) {
        this.runs = runs;
        this.executor = executor;
        this.scenarios = new ScenarioRunner(scenarioRuns, executor, users);
    }

    @Override
    public JobType type() {
        return JobType.ML_USE_CASE;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.PARALLEL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        UseCaseRunOrder.of(payload);
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) {
        long id = UseCaseRunOrder.of(payload).useCaseId();
        boolean admin = scenarios.isAdmin(context);
        UseCaseRunService.Started started = runs.start(context.username(), admin, id, context.jobId().toString());
        if (started.refused() != null) {
            return JobResult.failure(started.refused().code(), started.refused().message());
        }
        long run = started.runId();
        Failure failure = new UseCaseRunner(new Engine(context, admin, started.content().config()),
                new Recorder(context, run)).run(started.content().steps());
        if (failure != null) {
            return JobResult.failure(failure.code(), failure.message());
        }
        // if it was cancelled, the end of the job closes the run
        if (!context.isCancellationRequested() && !runs.complete(run)) {
            return JobResult.failure(ErrorCode.NOT_FOUND.name(), "Use case " + id + " was deleted while it was running");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(UseCaseRunOrder.USE_CASE_ID, id);
        result.put("runId", run);
        result.put("status", ScenarioRunServiceBean.COMPLETED);
        return JobResult.success(result);
    }

    private static String node(int index) {
        return "steps[" + index + "]";
    }

    /** Calculates with what there already is for scenarios and pipelines. */
    private final class Engine implements UseCaseRunner.Engine {

        private final JobContext context;
        private final boolean admin;
        private final Map<String, Object> config;

        private Engine(JobContext context, boolean admin, Map<String, Object> config) {
            this.context = context;
            this.admin = admin;
            this.config = config;
        }

        @Override
        public Result scenario(UseCaseStep step) {
            AtomicReference<PipelineOutcome> outcome = new AtomicReference<>();
            ScenarioRunner.Entry entry = scenarios.run(step.id(), Revision.FIXED, admin, context, (id, runId, run) -> {
                outcome.set(run.outcome());
                return Map.of();
            });
            if (entry.code() != null) {
                throw new UseCaseRunner.StepException(entry.code(), entry.message(), entry.runId());
            }
            return result(outcome.get(), entry.runId());
        }

        @Override
        public Result project(int index, UseCaseStep step, List<StackElement> stack) {
            PipelineRun run = executor.run(context.username(),
                    new PipelineRunRequest(step.id(), step.pipelineVersion(), List.of(), config, stack),
                    new JobStepEvents(context, node(index) + "."));
            return result(run.outcome(), null);
        }

        @Override
        public Result operation(UseCaseStep step, List<StackElement> stack) {
            return result(executor.runSteps(context.username(), UseCaseCheck.program(step), stack, config,
                    new Silent(context, step.name())), null);
        }

        /** @param outcome {@code null} if it was cancelled */
        private static Result result(PipelineOutcome outcome, Long scenarioRunId) {
            return outcome == null ? new Result(List.of(), Map.of(), List.of(), scenarioRunId, null)
                    : new Result(outcome.stack(), outcome.metrics(), outcome.saved(), scenarioRunId, null);
        }

        @Override
        public boolean isStopped() {
            return context.isCancellationRequested();
        }
    }

    /** Stores every step and tells it to whoever follows the job. */
    private final class Recorder implements UseCaseRunner.Listener {

        private final JobContext context;
        private final long run;

        private Recorder(JobContext context, long run) {
            this.context = context;
            this.run = run;
        }

        @Override
        public void started(int index, UseCaseStep step) {
            runs.stepStarted(run, index);
            JobStepEvents.emit(context, node(index), "STARTED", step.name());
        }

        @Override
        public void completed(int index, UseCaseStep step, Result result) {
            runs.stepCompleted(run, index, result);
            Comparison comparison = result.comparison();
            JobStepEvents.emit(context, node(index), "COMPLETED", step.name() + (comparison == null ? ""
                    : comparison.equal() ? ": equal" : ": " + comparison.differenceCount() + " differences"));
        }

        @Override
        public void failed(int index, UseCaseStep step, Failure failure, Long scenarioRunId) {
            runs.stepFailed(run, index, failure, scenarioRunId);
            JobStepEvents.emit(context, node(index), "FAILED", step.name() + ": " + failure.message());
        }
    }

    /** A step of its own is one step for whoever follows the job; only the end of the job matters here. */
    private record Silent(JobContext context, String step) implements StepListener {

        @Override
        public void started(int index, PipelineStep step) {
            // the use case has told it
        }

        @Override
        public void completed(int index, PipelineStep step, List<StackElement> stack, List<String> saved) {
            // the use case tells it
        }

        @Override
        public void failed(int index, PipelineStep step, String message) {
            // the use case tells it
        }

        @Override
        public void alert(int index, ProgramAlert alert) {
            JobStepEvents.emit(context, step, "ALERT", alert.signal() + ": " + alert.message());
        }

        @Override
        public boolean isStopped() {
            return context.isCancellationRequested();
        }
    }
}
