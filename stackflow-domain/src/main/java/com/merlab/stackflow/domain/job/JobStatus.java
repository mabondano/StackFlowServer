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

import java.util.EnumSet;
import java.util.Set;

/**
 * State of a job (D1.1) and the allowed changes of state (table of DISENO_CLASES_REST §4.1). The names are those of
 * {@code contract.job.JobStatuses}.
 */
public enum JobStatus {

    /** Stored, waits for a thread. */
    PENDING,
    /** A handler works on it. */
    RUNNING,
    /** Somebody asked to cancel it while it was running; the handler has not noticed yet. */
    CANCELLING,
    /** Final: finished with a result. */
    COMPLETED,
    /** Final: ended with an error, a timeout or a restart of the server. */
    FAILED,
    /** Final: cancelled before it finished. */
    CANCELLED;

    /** The states that may follow this one; none for a final state. */
    public Set<JobStatus> next() {
        return switch (this) {
            case PENDING -> EnumSet.of(RUNNING, CANCELLED);
            case RUNNING -> EnumSet.of(CANCELLING, COMPLETED, FAILED);
            case CANCELLING -> EnumSet.of(COMPLETED, FAILED, CANCELLED);
            case COMPLETED, FAILED, CANCELLED -> EnumSet.noneOf(JobStatus.class);
        };
    }

    /** {@code true} if a job in this state may change to {@code target}. Staying in the same state is no change. */
    public boolean canTransitionTo(JobStatus target) {
        return next().contains(target);
    }

    /** {@code true} if a job never leaves this state. */
    public boolean isFinal() {
        return next().isEmpty();
    }
}
