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
package com.merlab.stackflow.application.ml;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.ml.ExampleRun;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code ML_EXAMPLE} (E4.2): runs a demo of MerLabCore. They run one after the other, because {@code ExampleRunner} takes
 * the console of the whole program. A running demo cannot be stopped; the longest one takes about half a minute.
 *
 * <p>Payload: {@code {"key":"KMeans"}}. Result, with the fields of {@code AlgorithmResultDTO}:
 * {@code {"success":true,"consoleOutput":"…","chartHtml":"…"}}; without {@code chartHtml} if the demo draws nothing.</p>
 */
@ApplicationScoped
public class ExampleJobHandler implements JobHandler {

    public static final String KEY = "key";

    private final MLCoreService mlCore;

    @Inject
    public ExampleJobHandler(MLCoreService mlCore) {
        this.mlCore = mlCore;
    }

    @Override
    public JobType type() {
        return JobType.ML_EXAMPLE;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.SERIAL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        if (!(payload.get(KEY) instanceof String key) || key.isBlank()) {
            throw invalid(KEY, "must be the key of a demo, from GET /ml/examples");
        }
        payload.keySet().stream().filter(name -> !KEY.equals(name)).findFirst().ifPresent(name -> {
            throw invalid(name, "unknown field");
        });
        mlCore.example(key);
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid",
                List.of(new ErrorDetail("payload." + field, message)));
    }

    @Override
    public JobResult execute(Map<String, Object> payload, JobContext context) {
        String key = mlCore.example((String) payload.get(KEY)).id();
        context.emit(JobEvent.of(Instant.now(), key, "STARTED", null));
        ExampleRun run = mlCore.runExample(key);
        context.emit(JobEvent.of(Instant.now(), key, "COMPLETED", null));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("consoleOutput", run.console());
        if (run.chartHtml() != null) {
            result.put("chartHtml", run.chartHtml());
        }
        return JobResult.success(result);
    }
}
