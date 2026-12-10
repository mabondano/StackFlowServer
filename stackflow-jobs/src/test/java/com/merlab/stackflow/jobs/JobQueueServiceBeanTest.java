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
package com.merlab.stackflow.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.JobNotFinishedException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** {@link JobQueueServiceBean} (D4.1). */
@ExtendWith(MockitoExtension.class)
class JobQueueServiceBeanTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    @Mock
    JobQueueDao jobs;

    @InjectMocks
    JobQueueServiceBean service;

    private Job stored(String owner, JobStatus status) {
        Job job = new Job(JobId.create(), JobType.TEST_ECHO, status, Map.of(), null, null, owner, NOW, null, null);
        lenient().when(jobs.find(job.id())).thenReturn(Optional.of(job));
        return job;
    }

    @Test
    void theOwnerAndAnAdminSeeAJob() {
        Job job = stored("ana", JobStatus.RUNNING);
        assertEquals(job, service.get("ana", false, job.id()));
        assertEquals(job, service.get("boss", true, job.id()));
    }

    /** The same answer as for a job that does not exist, from every method. */
    @Test
    void theJobOfSomebodyElseDoesNotExist() {
        JobId id = stored("ana", JobStatus.COMPLETED).id();
        String message = "Job not found: " + id;
        assertEquals(message, assertThrows(NotFoundException.class, () -> service.get("eva", false, id)).getMessage());
        assertEquals(message, assertThrows(NotFoundException.class, () -> service.get(null, false, id)).getMessage());
        assertThrows(NotFoundException.class, () -> service.events("eva", false, id, 0));
        assertThrows(NotFoundException.class, () -> service.result("eva", false, id));
        verify(jobs, never()).events(any(), anyLong());
        verify(jobs, never()).result(any());
        assertThrows(NotFoundException.class, () -> service.get("boss", true, JobId.create()));
    }

    /** The user was deleted; the job stays (decided on 10.12.2026). */
    @Test
    void aJobWithoutOwnerIsOnlyForAnAdmin() {
        Job job = stored(null, JobStatus.COMPLETED);
        assertEquals(job, service.get("boss", true, job.id()));
        assertThrows(NotFoundException.class, () -> service.get("ana", false, job.id()));
        assertThrows(NotFoundException.class, () -> service.get(null, false, job.id()));
    }

    @Test
    void theListHasOnlyTheOwnJobs() {
        JobQuery ofEva = new JobQuery(JobType.TEST_ECHO, JobStatus.FAILED, "eva", 20, 10);
        JobQuery ofAna = new JobQuery(JobType.TEST_ECHO, JobStatus.FAILED, "ana", 20, 10);
        Job job = stored("ana", JobStatus.FAILED);
        when(jobs.list(ofAna)).thenReturn(List.of(job));
        when(jobs.count(ofAna)).thenReturn(21L);
        assertEquals(List.of(job), service.list("ana", false, ofEva), "asking for somebody else does not help");
        assertEquals(21, service.count("ana", false, ofEva));
        service.list("boss", true, ofEva);
        verify(jobs).list(ofEva);
    }

    @Test
    void withoutAUserThereIsNoList() {
        JobQuery all = new JobQuery(null, null, null, 0, 10);
        assertThrows(UnauthorizedException.class, () -> service.list(null, false, all));
        assertThrows(UnauthorizedException.class, () -> service.count(null, false, all));
        verifyNoInteractions(jobs);
    }

    @Test
    void eventsStartAfterTheSequence() {
        JobId id = stored("ana", JobStatus.RUNNING).id();
        List<JobEvent> events = List.of(new JobEvent(4, NOW, "echo", "RUNNING", null));
        when(jobs.events(id, 3)).thenReturn(events);
        assertEquals(events, service.events("ana", false, id, 3));
    }

    @ParameterizedTest
    @EnumSource(value = JobStatus.class, names = {"PENDING", "RUNNING", "CANCELLING"})
    void anUnfinishedJobHasNoResult(JobStatus status) {
        JobId id = stored("ana", status).id();
        assertEquals("Job " + id + " is " + status + " and has no result yet",
                assertThrows(JobNotFinishedException.class, () -> service.result("ana", false, id)).getMessage());
    }

    @Test
    void aFinishedJobHasAResultUnlessItWasCancelled() {
        JobId done = stored("ana", JobStatus.COMPLETED).id();
        when(jobs.result(done)).thenReturn(Optional.of(JobResult.success("hi")));
        assertEquals(Optional.of(JobResult.success("hi")), service.result("ana", false, done));
        JobId cancelled = stored("ana", JobStatus.CANCELLED).id();
        when(jobs.result(cancelled)).thenReturn(Optional.empty());
        assertTrue(service.result("ana", false, cancelled).isEmpty());
    }
}
