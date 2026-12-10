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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.job.PostProcessTask;
import com.merlab.stackflow.domain.job.PostProcessTask.State;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.PostProcessTaskDao;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** {@link PostProcessServiceBean} and {@link PostProcessStarterBean} (D6.1). */
class PostProcessServiceBeanTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private static final Logger[] LOGS = {Logger.getLogger(PostProcessServiceBean.class.getName()),
        Logger.getLogger(PostProcessStarterBean.class.getName())};

    private final Job running = Job.create(JobType.TEST_ECHO, Map.of(), "c0ffee", "ana", NOW)
            .transitionTo(JobStatus.RUNNING, NOW);
    private final Job completed = running.transitionTo(JobStatus.COMPLETED, NOW);

    private final PostProcessTaskDao tasks = mock(PostProcessTaskDao.class);
    private final JobQueueService jobs = mock(JobQueueService.class);
    private final WorkerService worker = mock(WorkerService.class);
    private final JobQueueDao queue = mock(JobQueueDao.class);
    private final PostProcessServiceBean service = new PostProcessServiceBean(tasks, jobs, worker,
            new PostProcessStarterBean(tasks, queue, worker), Runnable::run);

    @BeforeEach
    void silence() {
        for (Logger log : LOGS) {
            log.setLevel(Level.OFF); // some tests provoke errors on purpose
        }
    }

    @AfterEach
    void logAgain() {
        for (Logger log : LOGS) {
            log.setLevel(null);
        }
    }

    private PostProcessTask task(long id, JobStatus onStatus) {
        PostProcessTask task = new PostProcessTask(id, running.id(), JobType.TEST_ECHO, Map.of("text", "next"), onStatus,
                State.WAITING, null, NOW);
        when(tasks.find(id)).thenReturn(Optional.of(task));
        when(tasks.lockWaiting(id)).thenReturn(Optional.of(task));
        return task;
    }

    private void parentEnds(PostProcessTask... all) {
        when(queue.find(running.id())).thenReturn(Optional.of(completed));
        when(tasks.list(running.id())).thenReturn(List.of(all));
        service.onJobFinished(new JobFinishedEvent(running.id(), JobStatus.COMPLETED));
    }

    @Test
    void theRightStateStartsTheFollowUpForTheOwnerOfTheParent() {
        parentEnds(task(1, JobStatus.COMPLETED), task(2, JobStatus.FAILED));
        ArgumentCaptor<Job> stored = ArgumentCaptor.forClass(Job.class);
        verify(queue).save(stored.capture());
        Job job = stored.getValue();
        assertEquals(Map.of("text", "next"), job.payload());
        assertEquals("c0ffee", job.correlationId());
        assertEquals("ana", job.createdBy());
        verify(tasks).finish(1, State.STARTED, job.id());
        verify(worker).execute(job.id());
        verify(tasks).finish(2, State.SKIPPED, null);
    }

    @Test
    void aDecidedTaskIsNotDecidedAgain() {
        PostProcessTask task = task(1, JobStatus.COMPLETED);
        when(tasks.lockWaiting(1)).thenReturn(Optional.empty());
        when(tasks.list(running.id())).thenReturn(List.of(task));
        service.onJobFinished(new JobFinishedEvent(running.id(), JobStatus.COMPLETED));
        verifyNoInteractions(queue, worker);
        verify(tasks, never()).finish(eq(1L), any(), any());
    }

    @Test
    void aFollowUpThatIsNotPossibleAnyMoreIsSkipped() {
        doThrow(new CapabilityNotSupportedException("off")).when(worker).validate(any(), any());
        parentEnds(task(1, JobStatus.COMPLETED));
        verify(tasks).finish(1, State.SKIPPED, null);
    }

    @Test
    void oneProblemDoesNotStopTheOthers() {
        PostProcessTask first = task(1, JobStatus.COMPLETED);
        PostProcessTask second = task(2, JobStatus.COMPLETED);
        doThrow(new IllegalStateException("broken")).when(tasks).finish(eq(1L), any(), any());
        parentEnds(first, second);
        verify(tasks).finish(eq(2L), eq(State.STARTED), any());
        verify(worker, times(1)).execute(any());
    }

    @Test
    void attachingToARunningJobOnlyStoresIt() {
        when(jobs.get("ana", false, running.id())).thenReturn(running);
        when(tasks.save(eq(running.id()), eq(JobType.TEST_ECHO), eq(Map.of()), eq(JobStatus.FAILED), any()))
                .thenReturn(1L);
        PostProcessTask stored = task(1, JobStatus.FAILED);
        assertEquals(stored, service.add("ana", false, running.id(), JobType.TEST_ECHO, null, JobStatus.FAILED));
        verify(worker).validate(JobType.TEST_ECHO, Map.of());
        verify(tasks, never()).lockWaiting(1);
    }

    /** The job ends between the first look at it and the moment the task is stored. */
    @Test
    void aJobThatEndsMeanwhileStartsTheFollowUp() {
        when(jobs.get("ana", false, running.id())).thenReturn(running, completed);
        when(tasks.save(any(), any(), any(), any(), any())).thenReturn(1L);
        task(1, JobStatus.COMPLETED);
        when(queue.find(running.id())).thenReturn(Optional.of(completed));
        service.add("ana", false, running.id(), JobType.TEST_ECHO, Map.of(), JobStatus.COMPLETED);
        verify(tasks).finish(eq(1L), eq(State.STARTED), any());
        verify(worker).execute(any());
    }

    @Test
    void nobodyTouchesTheJobOfSomebodyElse() {
        when(jobs.get("eve", false, running.id())).thenThrow(new NotFoundException("Job not found"));
        assertThrows(NotFoundException.class,
                () -> service.add("eve", false, running.id(), JobType.TEST_ECHO, null, JobStatus.COMPLETED));
        assertThrows(NotFoundException.class, () -> service.list("eve", false, running.id()));
        verifyNoInteractions(tasks);
    }

    @Test
    void whatTheLastRunLeftBehindIsDecidedAtStart() {
        when(queue.find(running.id())).thenReturn(Optional.of(completed));
        PostProcessTask left = task(1, JobStatus.FAILED);
        when(tasks.leftBehind()).thenReturn(List.of(left));
        service.startLeftBehind();
        verify(tasks).finish(1, State.SKIPPED, null);
        when(tasks.leftBehind()).thenThrow(new IllegalStateException("broken"));
        service.startLeftBehind(); // the server starts all the same
    }
}
