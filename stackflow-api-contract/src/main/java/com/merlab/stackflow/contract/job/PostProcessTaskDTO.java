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
import jakarta.validation.constraints.Positive;
import java.util.Map;

/**
 * A follow-up job attached to another job: when the parent job ends in {@code onStatus}, the server starts a
 * job of {@code jobType} with {@code payload} ({@code /jobs/{jobId}/post-process-tasks}, table
 * {@code post_process_tasks}, {@code PostProcessServiceBean}).
 *
 * <p>Used in requests and responses. In {@code POST /jobs/{jobId}/post-process-tasks} only {@code jobType},
 * {@code payload} and {@code onStatus} are read; the server fills the rest.</p>
 *
 * <p>{@code status} of the task itself:</p>
 * <ul>
 *   <li>{@code WAITING}: the parent job has not ended yet;</li>
 *   <li>{@code STARTED}: the parent ended in {@code onStatus} and the job {@code startedJobId} was created;</li>
 *   <li>{@code SKIPPED}: the parent ended in another state.</li>
 * </ul>
 *
 * <p>Example: {@code {"id":5,"jobType":"DATA_IMPORT","payload":{"target":"dataset:3"},"onStatus":"COMPLETED",
 * "status":"STARTED","startedJobId":"43","createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id           task id; {@code null} in a request
 * @param jobType      type of the follow-up job, see {@link JobTypes}
 * @param payload      payload of the follow-up job; optional
 * @param onStatus     final state of the parent that triggers it: {@code COMPLETED}, {@code FAILED} or
 *                     {@code CANCELLED}; {@code null} in a request means {@code COMPLETED}
 * @param status       {@code WAITING}, {@code STARTED} or {@code SKIPPED}; only in responses
 * @param startedJobId id of the follow-up job once {@code STARTED}
 * @param createdAt    creation time, ISO-8601 text; only in responses
 */
public record PostProcessTaskDTO(
        @Positive Long id,
        @NotBlank @Pattern(regexp = JobTypes.PATTERN) String jobType,
        Map<String, Object> payload,
        @Pattern(regexp = "COMPLETED|FAILED|CANCELLED") String onStatus,
        @Pattern(regexp = "WAITING|STARTED|SKIPPED") String status,
        String startedJobId,
        String createdAt) {

    /** A request body with only the fields a client sets. */
    public static PostProcessTaskDTO request(String jobType, Map<String, Object> payload, String onStatus) {
        return new PostProcessTaskDTO(null, jobType, payload, onStatus, null, null, null);
    }

    /** The parent state that triggers the task; {@code COMPLETED} when {@code onStatus} is not given. */
    public String triggerStatus() {
        return onStatus == null ? JobStatuses.COMPLETED : onStatus;
    }
}
