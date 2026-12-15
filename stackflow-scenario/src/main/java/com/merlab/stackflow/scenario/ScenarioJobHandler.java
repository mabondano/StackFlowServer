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
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import com.merlab.stackflow.pipeline.JobStepEvents;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineRun;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@code ML_SCENARIO} (GSM6.1): runs scenarios one after the other. Payload: {@link ScenarioRunOrder}. Each one is a run of
 * its own in the history, and a failure does not stop the others. Who may run what is checked here again, with the roles
 * of today from the database.
 *
 * <p>Result: {@code {"runs":[{"scenarioId":5,"runId":17,"status":"COMPLETED"}]}}. If no scenario could be calculated, the
 * job fails with the first reason.</p>
 */
@ApplicationScoped
public class ScenarioJobHandler implements JobHandler {

    private static final Logger LOG = Logger.getLogger(ScenarioJobHandler.class.getName());

    private static final String FAILED = "FAILED";
    private static final String COMPLETED = "COMPLETED";
    private static final String ANALYST = "ANALYST";

    private final ScenarioRunService runs;
    private final PipelineExecutor executor;
    private final UserDao users;

    @Inject
    public ScenarioJobHandler(ScenarioRunService runs, PipelineExecutor executor, UserDao users) {
        this.runs = runs;
        this.executor = executor;
        this.users = users;
    }

    @Override
    public JobType type() {
        return JobType.ML_SCENARIO;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.PARALLEL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        ScenarioRunOrder.of(payload);
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) {
        ScenarioRunOrder order = ScenarioRunOrder.of(payload);
        Users user = context.username() == null ? null : users.findByUsername(context.username());
        boolean admin = ScenarioCheck.isAdmin(user);
        if (!admin && (user == null || user.getRolesList().stream().noneMatch(role -> ANALYST.equals(role.getName())))) {
            throw new ForbiddenException("Only an ANALYST or an ADMIN may run a scenario");
        }
        List<Entry> entries = new ArrayList<>();
        for (long id : order.scenarioIds()) {
            if (context.isCancellationRequested()) {
                break;
            }
            entries.add(run(id, order.revision(), admin, context));
        }
        if (entries.isEmpty() || entries.stream().anyMatch(entry -> entry.code() == null)) {
            return JobResult.success(Map.of("runs", entries.stream().map(Entry::toMap).toList()));
        }
        return JobResult.failure(entries.get(0).code(), entries.get(0).message());
    }

    private Entry run(long id, Revision revision, boolean admin, JobContext context) {
        String node = "scenario:" + id;
        ScenarioRunService.Started started = runs.start(context.username(), admin, id, revision,
                context.jobId().toString());
        if (started.request() == null) {
            return failed(node, context, new Entry(id, started.runId(),
                    ScenarioRunServiceBean.code(started.readiness()).name(), started.readiness().message()));
        }
        JobStepEvents.emit(context, node, "STARTED", "version " + started.request().version());
        Entry problem;
        try {
            PipelineRun run = executor.run(context.username(), started.request(),
                    new JobStepEvents(context, node + "."));
            if (context.isCancellationRequested()) { // the steps may not be complete; the end of the job closes the run
                return new Entry(id, started.runId(), null, null);
            }
            if (runs.complete(started.runId(), run)) {
                JobStepEvents.emit(context, node, COMPLETED, "run " + started.runId());
                return new Entry(id, started.runId(), null, null);
            }
            problem = new Entry(id, null, ErrorCode.NOT_FOUND.name(),
                    "Scenario " + id + " was deleted while it was running");
        } catch (StackflowException e) {
            problem = new Entry(id, started.runId(), e.code().name(), e.getMessage());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Unexpected error in scenario " + id + " of job " + context.jobId(), e);
            problem = new Entry(id, started.runId(), ErrorCode.INTERNAL_ERROR.name(),
                    "Unexpected error. Quote the job to find the cause in the server log.");
        }
        if (problem.runId() != null) {
            runs.fail(problem.runId(), problem.code(), problem.message());
        }
        return failed(node, context, problem);
    }

    private static Entry failed(String node, JobContext context, Entry entry) {
        JobStepEvents.emit(context, node, FAILED, entry.message());
        return entry;
    }

    /** One scenario in the result; {@code code} is {@code null} without an error. */
    private record Entry(long scenarioId, Long runId, String code, String message) {

        private Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("scenarioId", scenarioId);
            if (runId != null) {
                map.put("runId", runId);
            }
            map.put("status", code == null ? COMPLETED : FAILED);
            if (code != null) {
                map.put("error", Map.of("code", code, "message", message));
            }
            return map;
        }
    }
}
