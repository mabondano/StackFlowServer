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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** {@link JobRecoveryBean} (D3.6). */
@ExtendWith(MockitoExtension.class)
class JobRecoveryBeanTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private static final JobResult RESTART =
            JobResult.failure("SERVER_RESTART", "The server was restarted while the job was running");
    private static final Logger LOG = Logger.getLogger(JobRecoveryBean.class.getName());

    @Mock
    JobQueueDao jobs;

    @Mock
    WorkerService worker;

    private final Job first = waiting();
    private final Job second = waiting();
    private JobRecoveryBean recovery;

    private static Job waiting() {
        return Job.create(JobType.TEST_ECHO, Map.of(), null, null, NOW);
    }

    @BeforeEach
    void create() {
        LOG.setLevel(Level.OFF); // some tests provoke errors on purpose
        recovery = new JobRecoveryBean(jobs, new JobLifecycleBean(jobs, id -> { }), worker);
        lenient().when(jobs.findByStatus(any())).thenReturn(List.of());
        lenient().when(jobs.updateStatus(any(), eq(JobStatus.FAILED), any())).thenReturn(true);
    }

    @AfterEach
    void logAgain() {
        LOG.setLevel(null);
    }

    @Test
    void whatWasRunningHasFailed() {
        when(jobs.findByStatus(JobStatus.RUNNING)).thenReturn(List.of(first));
        when(jobs.findByStatus(JobStatus.CANCELLING)).thenReturn(List.of(second));
        recovery.recoverOrphans();
        for (Job job : List.of(first, second)) {
            verify(jobs).saveResult(job.id(), RESTART);
            verify(jobs).updateStatus(eq(job.id()), eq(JobStatus.FAILED), any());
        }
        verifyNoInteractions(worker);
    }

    @Test
    void whatWasWaitingStartsInTheSameOrder() {
        when(jobs.findByStatus(JobStatus.PENDING)).thenReturn(List.of(first, second));
        recovery.recoverOrphans();
        InOrder order = inOrder(worker);
        order.verify(worker).execute(first.id());
        order.verify(worker).execute(second.id());
        verifyNoMoreInteractions(worker);
    }

    @Test
    void oneProblemDoesNotStopTheOthers() {
        when(jobs.findByStatus(JobStatus.RUNNING)).thenReturn(List.of(first, second));
        doThrow(new IllegalStateException("broken")).when(jobs).saveResult(first.id(), RESTART);
        recovery.recoverOrphans();
        verify(jobs).saveResult(second.id(), RESTART);
    }

    @Test
    void theServerStartsAlsoIfTheJobsCannotBeRead() {
        when(jobs.findByStatus(any())).thenThrow(new IllegalStateException("broken"));
        assertDoesNotThrow(recovery::recoverOrphans);
    }
}
