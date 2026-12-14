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
package com.merlab.stackflow.application.data;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.jobs.ExecutionLane;
import com.merlab.stackflow.jobs.JobHandler;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The job {@code DATA_IMPORT} (F3.6): imports a large file in the background. Payload: {@code target}
 * ({@code SIGNAL} or {@code DATASET}), {@code fileId}, {@code format} and {@code options}, as in {@code ImportDTO}.
 * It runs with the rights of the user who created it.
 */
@ApplicationScoped
public class DataImportJobHandler implements JobHandler {

    public static final String TARGET = "target";
    public static final String FILE_ID = "fileId";
    public static final String FORMAT = "format";
    public static final String OPTIONS = "options";

    private static final Set<String> FIELDS = Set.of(TARGET, FILE_ID, FORMAT, OPTIONS);

    private final DataImportService imports;

    @Inject
    public DataImportJobHandler(DataImportService imports) {
        this.imports = imports;
    }

    @Override
    public JobType type() {
        return JobType.DATA_IMPORT;
    }

    @Override
    public ExecutionLane lane() {
        return ExecutionLane.PARALLEL;
    }

    @Override
    public void validate(Map<String, Object> payload) {
        payload.keySet().stream().filter(name -> !FIELDS.contains(name)).findFirst().ifPresent(name -> {
            throw invalid(name, "unknown field; known: " + FIELDS);
        });
        if (!"SIGNAL".equals(payload.get(TARGET)) && !"DATASET".equals(payload.get(TARGET))) {
            throw invalid(TARGET, "must be SIGNAL or DATASET");
        }
        if (payload.get(FILE_ID) == null || payload.get(FORMAT) == null) {
            throw invalid(payload.get(FILE_ID) == null ? FILE_ID : FORMAT, "is required");
        }
        if (payload.get(OPTIONS) != null && !(payload.get(OPTIONS) instanceof Map<?, ?>)) {
            throw invalid(OPTIONS, "must be an object");
        }
    }

    @Override
    @SuppressWarnings("unchecked") // validate has checked that options is an object
    public JobResult execute(Map<String, Object> payload, JobContext context) {
        String fileId = String.valueOf(payload.get(FILE_ID));
        context.emit(JobEvent.of(Instant.now(), "file:" + fileId, "STARTED", null));
        String ref = imports.run(context.username(), false, ElementType.valueOf((String) payload.get(TARGET)), fileId,
                String.valueOf(payload.get(FORMAT)), (Map<String, Object>) payload.getOrDefault(OPTIONS, Map.of()));
        context.emit(JobEvent.of(Instant.now(), ref, "COMPLETED", null));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ref", ref);
        result.put("id", Long.parseLong(ref.substring(ref.indexOf(':') + 1)));
        return JobResult.success(result);
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid",
                List.of(new ErrorDetail("payload." + field, message)));
    }
}
