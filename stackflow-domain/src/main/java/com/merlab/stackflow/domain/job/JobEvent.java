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
import java.util.Objects;

/**
 * One progress message of a running job (D1.2), such as "step fft COMPLETED, 1024 samples".
 *
 * @param sequence  position in the job, starting at 1; {@value #NOT_STORED} until the event is stored
 * @param timestamp when it happened
 * @param node      step or operator that sent it; may be {@code null}
 * @param status    state of that step as the engine names it, for example {@code STARTED}; not a {@link JobStatus}
 * @param message   free text; may be {@code null}
 */
public record JobEvent(long sequence, Instant timestamp, String node, String status, String message) {

    /** Sequence of an event that has no position yet. */
    public static final long NOT_STORED = 0;

    public JobEvent {
        Objects.requireNonNull(timestamp, "timestamp");
        Objects.requireNonNull(status, "status");
        if (sequence < 0) {
            throw new IllegalArgumentException("sequence must not be negative: " + sequence);
        }
    }

    /** A new event; it gets its sequence when it is stored. */
    public static JobEvent of(Instant timestamp, String node, String status, String message) {
        return new JobEvent(NOT_STORED, timestamp, node, status, message);
    }

    /** The event with its position in the job. */
    public JobEvent withSequence(long position) {
        return new JobEvent(position, timestamp, node, status, message);
    }
}
