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

import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.storage.dao.UserDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;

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

    private final ScenarioRunner runner;

    @Inject
    public ScenarioJobHandler(ScenarioRunService runs, PipelineExecutor executor, UserDao users) {
        this.runner = new ScenarioRunner(runs, executor, users);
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
        List<ScenarioRunner.Entry> entries = runner.run(order, runner.isAdmin(context), context,
                (id, runId, run) -> Map.of());
        return ScenarioRunner.result(entries, Map.of());
    }
}
