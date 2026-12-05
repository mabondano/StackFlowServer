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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * State of one job: {@code GET /jobs/{jobId}}, and the items of {@code GET /jobs?type=&status=&offset=&limit=}
 * (a {@code PageDTO<JobDTO>}).
 *
 * <p>Example: {@code {"jobId":"42","type":"ML_ALGORITHM","status":"RUNNING","createdAt":"2026-12-05T12:00:00Z",
 * "startedAt":"2026-12-05T12:00:01Z","correlationId":"c0ffee"}}</p>
 *
 * @param jobId         job id, as used in {@code /jobs/{jobId}}
 * @param type          job type, see {@link JobTypes}
 * @param status        current state, see {@link JobStatuses}
 * @param createdAt     when the job was accepted, ISO-8601 text
 * @param startedAt     when a worker started it; {@code null} while {@code PENDING}
 * @param finishedAt    when it reached a final state; {@code null} until then
 * @param correlationId {@code X-Correlation-Id} of the request that created it; optional
 */
public record JobDTO(
        @NotBlank String jobId,
        @NotBlank @Pattern(regexp = JobTypes.PATTERN) String type,
        @NotBlank @Pattern(regexp = JobStatuses.PATTERN) String status,
        @NotBlank String createdAt,
        String startedAt,
        String finishedAt,
        String correlationId) {

    /** Whether the job is in a final state ({@code COMPLETED}, {@code FAILED} or {@code CANCELLED}). */
    public boolean finished() {
        return JobStatuses.isFinal(status);
    }
}
