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
package com.merlab.stackflow.contract.job;

import com.merlab.stackflow.contract.common.ErrorDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Body of {@code GET /jobs/{jobId}/result}, only for a job in a final state (otherwise 409
 * {@code JOB_NOT_FINISHED}).
 *
 * <p>{@code result} is polymorphic: its shape depends on {@code type} (DISENO_CLASES_REST §3.2), e.g. an
 * {@code MlRunResponse} for ML jobs and a {@code QueryResponse} for RAG jobs. The server puts the typed DTO
 * in it and JSON-B/Jackson write it by its runtime class; a client reads it as a JSON object and converts it
 * by {@code type}. The contract has no JSON annotations, so there is no type id inside {@code result}.</p>
 *
 * <ul>
 *   <li>{@code COMPLETED}: {@code result} set (may still be {@code null} for jobs without output), no error;</li>
 *   <li>{@code FAILED}: {@code error} says why (e.g. {@code UPSTREAM_TIMEOUT}, {@code SERVER_RESTART});</li>
 *   <li>{@code CANCELLED}: neither.</li>
 * </ul>
 *
 * <p>Example: {@code {"jobId":"42","type":"TEST_ECHO","status":"COMPLETED","result":{"echo":"hi"},
 * "completedAt":"2026-12-05T12:00:03Z"}}</p>
 *
 * @param jobId       job id
 * @param type        job type, see {@link JobTypes}; tells how to read {@code result}
 * @param status      final state: {@code COMPLETED}, {@code FAILED} or {@code CANCELLED}
 * @param result      type-specific output; {@code null} unless {@code COMPLETED}
 * @param error       why the job failed; only for {@code FAILED}
 * @param completedAt when the job reached its final state, ISO-8601 text
 */
public record JobResultDTO(
        @NotBlank String jobId,
        @NotBlank @Pattern(regexp = JobTypes.PATTERN) String type,
        @NotBlank @Pattern(regexp = "COMPLETED|FAILED|CANCELLED") String status,
        Object result,
        @Valid ErrorDTO error,
        @NotBlank String completedAt) {

    /** Whether the job completed successfully. */
    public boolean succeeded() {
        return JobStatuses.COMPLETED.equals(status);
    }
}
