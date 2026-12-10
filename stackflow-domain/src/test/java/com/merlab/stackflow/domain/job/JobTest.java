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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.ConflictException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link Job} (D1.2). */
class JobTest {

    private static final Instant CREATED = Instant.parse("2026-12-10T12:00:00Z");
    private static final Instant STARTED = CREATED.plusSeconds(1);
    private static final Instant FINISHED = CREATED.plusSeconds(9);

    private static Job job() {
        return Job.create(JobType.TEST_ECHO, Map.of("text", "private input"), "c0ffee", "grace", CREATED);
    }

    @Test
    void aJobKeepsTheTimesOfItsLife() {
        Job pending = job();
        assertEquals(JobStatus.PENDING, pending.status());
        assertNull(pending.startedAt());

        Job running = pending.transitionTo(JobStatus.RUNNING, STARTED).withEngineRunId("run-7");
        assertEquals(STARTED, running.startedAt());
        assertNull(running.finishedAt());

        Job completed = running.transitionTo(JobStatus.COMPLETED, FINISHED);
        assertEquals(new Job(pending.id(), JobType.TEST_ECHO, JobStatus.COMPLETED, Map.of("text", "private input"),
                "run-7", "c0ffee", "grace", CREATED, STARTED, FINISHED), completed);
        assertEquals(JobStatus.PENDING, pending.status(), "the old object does not change");
    }

    @Test
    void cancellingIsNotTheEndYet() {
        Job cancelling = job().transitionTo(JobStatus.RUNNING, STARTED).transitionTo(JobStatus.CANCELLING, STARTED);
        assertNull(cancelling.finishedAt());
        assertEquals(FINISHED, cancelling.transitionTo(JobStatus.CANCELLED, FINISHED).finishedAt());
        Job neverStarted = job().transitionTo(JobStatus.CANCELLED, FINISHED);
        assertNull(neverStarted.startedAt());
        assertEquals(FINISHED, neverStarted.finishedAt());
    }

    @Test
    void aForbiddenChangeIsAConflict() {
        Job job = job();
        ConflictException e = assertThrows(ConflictException.class,
                () -> job.transitionTo(JobStatus.COMPLETED, FINISHED));
        assertEquals("Job " + job.id() + " is PENDING and cannot become COMPLETED", e.getMessage());
    }

    @Test
    void thePayloadIsACopyAndNeverInTheLog() {
        Map<String, Object> input = new HashMap<>();
        input.put("text", "private input");
        input.put("nothing", null);
        Job job = Job.create(JobType.TEST_ECHO, input, null, null, CREATED);
        input.clear();
        assertTrue(job.payload().containsKey("nothing"), "JSON null is kept");
        assertThrows(UnsupportedOperationException.class, () -> job.payload().clear());
        assertFalse(job.toString().contains("private input"));
        assertEquals(Map.of(), Job.create(JobType.TEST_ECHO, null, null, null, CREATED).payload());
    }
}
