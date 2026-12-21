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
package com.merlab.stackflow.adapter.jakarta.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.job.JobResultDTO;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link JobMapper} (D4.2). */
class JobMapperTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private static final Job PENDING = Job.create(JobType.TEST_ECHO, Map.of(), "c0ffee", "ana", NOW);
    private static final String ID = PENDING.id().toString();

    private static Job ended(JobStatus status) {
        return new Job(PENDING.id(), JobType.TEST_ECHO, status, Map.of(), null, "c0ffee", "ana", NOW, NOW.plusSeconds(1),
                NOW.plusSeconds(3));
    }

    @Test
    void aWrongIdIsAJobThatDoesNotExist() {
        assertEquals(JobId.parse(ID), JobMapper.toId(" " + ID + " "));
        assertEquals("Job not found: 42", assertThrows(NotFoundException.class, () -> JobMapper.toId("42")).getMessage());
    }

    @Test
    void emptyFiltersDoNotFilter() {
        assertEquals(new JobQuery(null, null, null, 0, 50), JobMapper.toQuery(null, "", " ", 0, 50));
        assertEquals(new JobQuery(JobType.TEST_ECHO, JobStatus.FAILED, null, 10, 5),
                JobMapper.toQuery("TEST_ECHO", "FAILED", null, 10, 5));
        assertEquals(new JobQuery(null, null, null, "schedule-3", 0, 50),
                JobMapper.toQuery(null, null, "schedule-3", 0, 50));
        assertEquals("must be one of PENDING, RUNNING, CANCELLING, COMPLETED, FAILED, CANCELLED",
                assertThrows(ValidationFailedException.class, () -> JobMapper.toQuery(null, "failed", null, 0, 50))
                        .details().get(0).message());
    }

    @Test
    void jobsAndEvents() {
        assertEquals(new JobDTO(ID, "TEST_ECHO", "PENDING", "2026-12-10T12:00:00Z", null, null, "c0ffee"),
                JobMapper.toDTO(PENDING));
        assertEquals("2026-12-10T12:00:03Z", JobMapper.toDTO(ended(JobStatus.COMPLETED)).finishedAt());
        assertEquals(7, JobMapper.toEventsDTO(PENDING, 5, List.of(new JobEvent(6, NOW, "a", "STARTED", null),
                new JobEvent(7, NOW, "a", "COMPLETED", "done"))).nextSequence());
        assertEquals(5, JobMapper.toEventsDTO(PENDING, 5, List.of()).nextSequence());
    }

    @Test
    void results() {
        JobResultDTO good = JobMapper.toResultDTO(ended(JobStatus.COMPLETED), JobResult.success(Map.of("echo", "hi")));
        assertEquals(Map.of("echo", "hi"), good.result());
        assertNull(good.error());
        assertEquals("2026-12-10T12:00:03Z", good.completedAt());

        JobResultDTO late = JobMapper.toResultDTO(ended(JobStatus.FAILED), JobResult.failure("UPSTREAM_TIMEOUT", "slow"));
        assertEquals(504, late.error().status());
        assertEquals("slow", late.error().message());
        assertEquals("c0ffee", late.error().correlationId());
        assertNull(late.result());

        JobResultDTO restart = JobMapper.toResultDTO(ended(JobStatus.FAILED), JobResult.failure("SERVER_RESTART", null));
        assertEquals(500, restart.error().status());
        assertEquals("SERVER_RESTART", restart.error().message());

        JobResultDTO cancelled = JobMapper.toResultDTO(ended(JobStatus.CANCELLED), null);
        assertNull(cancelled.result());
        assertNull(cancelled.error());
    }
}
