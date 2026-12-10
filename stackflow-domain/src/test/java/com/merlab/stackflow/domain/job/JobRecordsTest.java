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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** {@link JobEvent}, {@link JobResult} and {@link JobQuery} (D1.2). */
class JobRecordsTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    @Test
    void anEventGetsItsSequenceLater() {
        JobEvent event = JobEvent.of(NOW, "fft", "COMPLETED", "1024 samples");
        assertEquals(JobEvent.NOT_STORED, event.sequence());
        assertEquals(new JobEvent(3, NOW, "fft", "COMPLETED", "1024 samples"), event.withSequence(3));
        assertThrows(IllegalArgumentException.class, () -> event.withSequence(-1));
        assertThrows(NullPointerException.class, () -> JobEvent.of(NOW, "fft", null, null));
    }

    @Test
    void aResultIsAValueOrAnError() {
        assertEquals(new JobResult(true, 42, null, null), JobResult.success(42));
        assertEquals(new JobResult(false, null, "UPSTREAM_TIMEOUT", "no answer"),
                JobResult.failure("UPSTREAM_TIMEOUT", "no answer"));
        assertThrows(IllegalArgumentException.class, () -> new JobResult(true, 42, "CODE", null));
        assertThrows(IllegalArgumentException.class, () -> new JobResult(false, 42, "CODE", null));
        assertThrows(NullPointerException.class, () -> JobResult.failure(null, "no code"));
    }

    @Test
    void aQueryNeedsAPage() {
        assertEquals(50, new JobQuery(null, null, null, 0, 50).limit());
        assertThrows(IllegalArgumentException.class, () -> new JobQuery(null, null, null, -1, 50));
        assertThrows(IllegalArgumentException.class, () -> new JobQuery(null, null, null, 0, 0));
    }
}
