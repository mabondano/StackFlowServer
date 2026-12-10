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
package com.merlab.stackflow.domain.job;

import java.time.Instant;
import java.util.Map;

/**
 * A follow-up of a job (D6.1): when the parent job ends in {@code onStatus}, a job of {@code jobType} starts. Immutable.
 *
 * @param id           given by the database
 * @param parent       the job it waits for
 * @param jobType      type of the follow-up job
 * @param payload      its input; never {@code null}
 * @param onStatus     final state of the parent that starts it
 * @param state        what has become of it
 * @param startedJobId the follow-up job; only if {@code STARTED}
 * @param createdAt    when it was attached
 */
public record PostProcessTask(long id, JobId parent, JobType jobType, Map<String, Object> payload, JobStatus onStatus,
        State state, JobId startedJobId, Instant createdAt) {

    /** State of the task itself, not of its job. */
    public enum State {
        /** The parent has not ended yet. */
        WAITING,
        /** The follow-up job was created. */
        STARTED,
        /** The parent ended in another state, or the follow-up job could not be created. */
        SKIPPED
    }
}
