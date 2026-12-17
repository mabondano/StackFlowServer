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

import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@code ML_PIPELINE} (GSM3.2): runs the program of a project. Payload: {@link PipelineRunRequest}. Result: the fields of
 * {@code PipelineRunResultDTO}. Each step gives the events {@code STARTED} and {@code COMPLETED}, or {@code FAILED}, with
 * the node {@code steps[0]}; with {@code batch}, the parts are told instead,
 * with the node {@code parts[0]}. A cancelled job stops before its next step.
 */
@ApplicationScoped
public class PipelineJobHandler implements JobHandler {

    private final PipelineExecutor executor;

    @Inject
    public PipelineJobHandler(PipelineExecutor executor) {
        this.executor = executor;
    }

    @Override
    public JobType type() {
        return JobType.ML_PIPELINE;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.PARALLEL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        executor.validate(PipelineRunRequest.of(payload));
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) {
        PipelineRun run = executor.run(context.username(), PipelineRunRequest.of(payload), new JobStepEvents(context, ""));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("projectId", run.projectId());
        result.put("pipelineVersion", run.version());
        result.put("config", run.config());
        result.put("data", run.data().stream().map(used -> Map.of("ref", used.ref(), "sha256", used.sha256())).toList());
        result.put("outputs", run.outcome().stack().stream().map(PipelineRunRequest::toMap).toList());
        result.put("metrics", run.outcome().metrics());
        result.put("saved", run.outcome().saved());
        if (!run.outcome().alerts().isEmpty()) {
            result.put("alerts", run.outcome().alerts().stream().map(alert -> Map.of("program", alert.program(),
                    "signal", alert.signal(), "message", alert.message())).toList());
        }
        return JobResult.success(result);
    }
}
