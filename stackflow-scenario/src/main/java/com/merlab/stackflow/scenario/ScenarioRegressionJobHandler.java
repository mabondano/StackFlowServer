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
import com.merlab.stackflow.pipeline.JobStepEvents;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.storage.dao.UserDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code SCENARIO_REGRESSION} (GSM7.2): runs scenarios as {@link ScenarioJobHandler} does and compares each result with
 * the reference. Payload: {@link ScenarioRegressionOrder}.
 *
 * <p>Result: {@code {"passed":false,"runs":[{"scenarioId":5,"runId":23,"status":"COMPLETED","comparison":{…}}]}}, with
 * the comparison as in {@code ScenarioCompareDTO}. {@code passed} says whether all of them ran and are equal. Different
 * results are a result, not an error: the job is {@code COMPLETED}.</p>
 */
@ApplicationScoped
public class ScenarioRegressionJobHandler implements JobHandler {

    private static final String COMPARISON = "comparison";

    private final ScenarioRunService runs;
    private final ScenarioRunner runner;

    @Inject
    public ScenarioRegressionJobHandler(ScenarioRunService runs, PipelineExecutor executor, UserDao users) {
        this.runs = runs;
        this.runner = new ScenarioRunner(runs, executor, users);
    }

    @Override
    public JobType type() {
        return JobType.SCENARIO_REGRESSION;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.PARALLEL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        ScenarioRegressionOrder.of(payload);
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) {
        ScenarioRegressionOrder order = ScenarioRegressionOrder.of(payload);
        boolean admin = runner.isAdmin(context);
        List<Long> ids = order.scenarioIds().isEmpty() ? runs.withReference(context.username(), admin)
                : order.scenarioIds();
        List<ScenarioRunner.Entry> entries = runner.run(new ScenarioRunOrder(ids, order.revision()), admin, context,
                (id, runId, run) -> compare(id, runId, order.tolerance(), context));
        Map<String, Object> more = new LinkedHashMap<>();
        more.put("passed", entries.stream().allMatch(entry -> entry.more().get(COMPARISON) instanceof Map<?, ?> found
                && Boolean.TRUE.equals(found.get("equal"))));
        return ScenarioRunner.result(entries, more);
    }

    private Map<String, Object> compare(long id, long run, double tolerance, JobContext context) {
        Comparison comparison = runs.compareToReference(id, run, tolerance);
        JobStepEvents.emit(context, "scenario:" + id, "COMPARED", (comparison.equal() ? "equal to run "
                : "differences: " + comparison.differenceCount() + ", with run ") + comparison.runA()
                + (comparison.changed().isEmpty() ? "" : "; changed: " + String.join(", ", comparison.changed())));
        return Map.of(COMPARISON, comparison.toMap());
    }
}
