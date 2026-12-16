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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Users;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** {@link OrchestratorServiceBean} (D3.4); the mocked DAO keeps the state of one job. */
@ExtendWith(MockitoExtension.class)
class OrchestratorServiceBeanTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    @Mock
    JobQueueDao jobs;

    @Mock
    WorkerService worker;

    @Mock
    UserDao users;

    private Job job = Job.create(JobType.TEST_ECHO, Map.of(), null, "ana", NOW);
    private final JobId id = job.id();
    private OrchestratorServiceBean orchestrator;

    @BeforeEach
    void create() {
        orchestrator = new OrchestratorServiceBean(worker, new JobLifecycleBean(jobs, id -> { }), users);
        lenient().when(users.findByUsername("ana")).thenReturn(new Users());
        lenient().when(jobs.find(id)).thenAnswer(call -> Optional.of(job));
        lenient().when(jobs.updateStatus(eq(id), any(), any())).thenAnswer(call -> {
            JobStatus target = call.getArgument(1);
            if (!job.status().canTransitionTo(target)) {
                return false;
            }
            job = job.transitionTo(target, NOW);
            return true;
        });
    }

    @Test
    void aJobIsCheckedThenStoredThenStarted() {
        JobId created = orchestrator.scheduleJob(JobType.TEST_ECHO, null, "c0ffee", "ana");
        ArgumentCaptor<Job> stored = ArgumentCaptor.forClass(Job.class);
        InOrder order = inOrder(worker, jobs);
        order.verify(worker).validate(JobType.TEST_ECHO, Map.of());
        order.verify(jobs).save(stored.capture());
        order.verify(worker).execute(created);
        Job saved = stored.getValue();
        assertEquals(created, saved.id());
        assertEquals(JobStatus.PENDING, saved.status());
        assertEquals("c0ffee", saved.correlationId());
        assertEquals("ana", saved.createdBy());
    }

    @Test
    void anEventStartsAJobOrTellsWhyNot() {
        OrchestratorService.Triggered started = orchestrator.triggerEvent("alert-7", JobType.TEST_ECHO, null, "ana", null);
        assertEquals(null, started.error());
        ArgumentCaptor<Job> stored = ArgumentCaptor.forClass(Job.class);
        verify(jobs).save(stored.capture());
        assertEquals(started.job(), stored.getValue().id());
        assertEquals("alert-7", stored.getValue().correlationId());
        assertEquals(new OrchestratorService.Triggered(null, "not ready"),
                orchestrator.triggerEvent("alert-8", JobType.TEST_ECHO, null, "ana", () -> {
                    throw new ConflictException("not ready");
                }));
        assertEquals(null, orchestrator.triggerEvent("alert-9", JobType.TEST_ECHO, null, "gone", null).job());
        verify(jobs).save(any()); // only the first one
    }

    @Test
    void theCallerCanWaitForTheEnd() {
        CompletableFuture<JobResult> end = new CompletableFuture<>();
        when(worker.execute(any())).thenReturn(end);
        OrchestratorService.StartedJob started = orchestrator.startJob(JobType.TEST_ECHO, null, null, "ana");
        assertEquals(Optional.empty(), started.await(Duration.ofMillis(5)), "it still runs");
        end.complete(JobResult.success("hi"));
        assertEquals(Optional.of(JobResult.success("hi")), started.await(Duration.ofSeconds(5)));
        CompletableFuture<JobResult> cancelled = new CompletableFuture<>();
        cancelled.completeExceptionally(new CancellationException());
        assertEquals(Optional.empty(), new OrchestratorService.StartedJob(id, cancelled).await(Duration.ofSeconds(5)));
    }

    @Test
    void aWrongInputGivesNoJob() {
        doThrow(new CapabilityNotSupportedException("no")).when(worker).validate(any(), any());
        assertThrows(CapabilityNotSupportedException.class,
                () -> orchestrator.scheduleJob(JobType.RAG_QUERY, Map.of(), null, "ana"));
        verifyNoInteractions(jobs);
        verify(worker, never()).execute(any());
    }

    @Test
    void aDeletedUserCreatesNoJob() {
        assertThrows(UnauthorizedException.class,
                () -> orchestrator.scheduleJob(JobType.TEST_ECHO, Map.of(), null, "gone"));
        verifyNoInteractions(jobs, worker);
    }

    @Test
    void aWaitingJobIsCancelledAtOnce() {
        assertTrue(orchestrator.cancel(id));
        assertEquals(JobStatus.CANCELLED, job.status());
        assertTrue(orchestrator.cancel(id), "twice changes nothing");
        verify(worker, never()).requestCancel(any());
    }

    /** The second call must not turn {@code CANCELLING} into {@code CANCELLED}: the handler is still working. */
    @Test
    void aRunningJobIsAskedToStop() {
        job = job.transitionTo(JobStatus.RUNNING, NOW);
        assertTrue(orchestrator.cancel(id));
        assertTrue(orchestrator.cancel(id));
        assertEquals(JobStatus.CANCELLING, job.status());
        verify(worker, times(2)).requestCancel(id);
    }

    @Test
    void aFinishedJobStaysAsItIs() {
        job = job.transitionTo(JobStatus.RUNNING, NOW).transitionTo(JobStatus.COMPLETED, NOW);
        assertFalse(orchestrator.cancel(id));
        assertEquals(JobStatus.COMPLETED, job.status());
        JobId unknown = JobId.create();
        assertThrows(NotFoundException.class, () -> orchestrator.cancel(unknown));
    }
}
