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

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

/**
 * Body of {@code GET /jobs/{jobId}/events?after={seq}}: the events newer than {@code after}, for polling.
 *
 * <p>{@code events} holds the events with {@code sequence > after}, in order. {@code nextSequence} is the
 * value to send as {@code after} in the next call: the sequence of the last event returned, or {@code after}
 * itself when there are none. A client polls until {@code status} is final ({@link JobStatuses#FINAL}) and
 * then reads {@code /jobs/{jobId}/result}.</p>
 *
 * <p>Example: {@code {"jobId":"42","status":"RUNNING","nextSequence":3,"events":[{"sequence":3,...}]}}</p>
 *
 * @param jobId        job id
 * @param status       current job state, see {@link JobStatuses}
 * @param nextSequence {@code after} for the next poll
 * @param events       new events in sequence order; empty if none
 */
public record JobEventsDTO(
        @NotBlank String jobId,
        @NotBlank @Pattern(regexp = JobStatuses.PATTERN) String status,
        @PositiveOrZero long nextSequence,
        @NotNull List<@NotNull @Valid JobEventDTO> events) {

    /** Whether the job is in a final state, so polling can stop. */
    public boolean finished() {
        return JobStatuses.isFinal(status);
    }
}
