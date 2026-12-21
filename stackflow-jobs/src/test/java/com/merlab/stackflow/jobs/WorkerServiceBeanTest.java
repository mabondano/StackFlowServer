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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UpstreamTimeoutException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** {@link WorkerServiceBean} (D3.2) in the same thread; the mocked DAO keeps the state of one job. */
@ExtendWith(MockitoExtension.class)
class WorkerServiceBeanTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    /** Kept in a field: java.util.logging forgets loggers that nobody holds. */
    private static final Logger WORKER_LOG = Logger.getLogger(WorkerServiceBean.class.getName());

    @Mock
    JobQueueDao jobs;

    /** No time limit, no retries and no pause, unless a test says so. */
    @Mock
    JobLimitsBean limits;

    private Job job = Job.create(JobType.TEST_ECHO, Map.of("text", "hola"), "c0ffee", "ana", NOW);
    private final JobId id = job.id();
    private WorkerServiceBean worker;
    private ExecutionLane lane = ExecutionLane.PARALLEL;
    private final List<String> usedLanes = new ArrayList<>();

    private interface Work {
        JobResult run(Map<String, Object> payload, JobContext context) throws Exception;
    }

    private JobHandler handler(Work work) {
        return new JobHandler() {
            @Override
            public JobType type() {
                return JobType.TEST_ECHO;
            }

            @Override
            public ExecutionLane lane() {
                return lane;
            }

            @Override
            public JobResult execute(Map<String, Object> payload, JobContext context) throws Exception {
                return work.run(payload, context);
            }
        };
    }

    private CompletableFuture<JobResult> execute(Work work) {
        worker = new WorkerServiceBean(List.of(handler(work)), new JobLifecycleBean(jobs, id -> { }), limits, in("parallel"), in("serial"));
        return worker.execute(id);
    }

    @BeforeEach
    void oneJob() {
        WORKER_LOG.setLevel(Level.OFF); // some tests provoke unexpected errors on purpose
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

    @AfterEach
    void logAgain() {
        WORKER_LOG.setLevel(null);
    }

    @Test
    void aJobRunsToItsEnd() {
        JobEvent event = JobEvent.of(NOW, "echo", "COMPLETED", null);
        CompletableFuture<JobResult> future = execute((payload, context) -> {
            assertEquals(JobStatus.RUNNING, job.status());
            assertEquals(id, context.jobId());
            assertEquals("c0ffee", context.correlationId());
            context.emit(event);
            return JobResult.success(payload.get("text"));
        });
        assertEquals(JobResult.success("hola"), future.join());
        assertEquals(JobStatus.COMPLETED, job.status());
        verify(jobs).appendEvent(id, event);
        verify(jobs).saveResult(id, JobResult.success("hola"));
        assertFalse(worker.requestCancel(id), "it is not running any more");
    }

    @Test
    void theHandlerDecidesTheLane() {
        execute((payload, context) -> JobResult.success(null)).join();
        job = waitingAgain();
        lane = ExecutionLane.SERIAL;
        execute((payload, context) -> JobResult.success(null)).join();
        assertEquals(List.of("parallel", "serial"), usedLanes);
    }

    /** The server is stopping: the job waits for the next start. */
    @Test
    void aJobWithoutThreadStaysPending() {
        Executor closed = work -> {
            throw new RejectedExecutionException("closed");
        };
        worker = new WorkerServiceBean(List.of(), new JobLifecycleBean(jobs, id -> { }), limits, closed, closed);
        assertThrows(CompletionException.class, worker.execute(id)::join);
        assertEquals(JobStatus.PENDING, job.status());
    }

    @Test
    void expectedFailuresKeepTheirReason() {
        JobResult reported = JobResult.failure("UNPROCESSABLE_RESULT", "empty matrix");
        assertEquals(reported, execute((payload, context) -> reported).join());
        assertEquals(JobStatus.FAILED, job.status());
        verify(jobs).saveResult(id, reported);
    }

    @Test
    void anExceptionOfTheServerKeepsItsCode() {
        JobResult result = execute((payload, context) -> {
            throw new UpstreamTimeoutException("ModelForge", "ModelForge did not answer", null);
        }).join();
        assertEquals(JobResult.failure("UPSTREAM_TIMEOUT", "ModelForge did not answer"), result);
        assertEquals(JobStatus.FAILED, job.status());
    }

    @Test
    void anUnexpectedErrorShowsNoInternals() {
        JobResult hidden = JobResult.failure("INTERNAL_ERROR", WorkerServiceBean.INTERNAL_ERROR_MESSAGE);
        assertEquals(hidden, execute((payload, context) -> {
            throw new IllegalStateException("secret path");
        }).join());
        assertEquals(JobStatus.FAILED, job.status());
    }

    @Test
    void alsoAnErrorOfTheJvmEndsTheJob() {
        execute((payload, context) -> {
            throw new StackOverflowError();
        }).join();
        assertEquals(JobStatus.FAILED, job.status());
    }

    @Test
    void aHandlerWithoutResultIsAnError() {
        assertEquals("INTERNAL_ERROR", execute((payload, context) -> null).join().errorCode());
    }

    @Test
    void aResultThatCannotBeStoredFailsTheJob() {
        doThrow(new IllegalArgumentException("no JSON")).when(jobs)
                .saveResult(eq(id), argThat(result -> result != null && result.success()));
        assertEquals("INTERNAL_ERROR", execute((payload, context) -> JobResult.success(new Object())).join().errorCode());
        assertEquals(JobStatus.FAILED, job.status());
    }

    @Test
    void aTemporaryFailureIsTriedAgain() {
        when(limits.retries(JobType.TEST_ECHO)).thenReturn(2);
        AtomicInteger calls = new AtomicInteger();
        assertEquals(JobResult.success(3), execute((payload, context) -> {
            if (calls.incrementAndGet() < 3) {
                throw new UpstreamTimeoutException("ModelForge", "no answer", null);
            }
            return JobResult.success(calls.get());
        }).join());
        assertEquals(JobStatus.COMPLETED, job.status());
        verify(jobs).appendEvent(eq(id), argThat(event -> event.status().equals("RETRYING")
                && event.message().equals("Attempt 2 of 3 after UPSTREAM_TIMEOUT: no answer")));
        verify(limits).pause(2);
    }

    @Test
    void afterTheLastAttemptTheFailureStays() {
        when(limits.retries(JobType.TEST_ECHO)).thenReturn(2);
        AtomicInteger calls = new AtomicInteger();
        JobResult failure = JobResult.failure("ENGINE_UNAVAILABLE", "down");
        assertEquals(failure, execute((payload, context) -> {
            calls.incrementAndGet();
            return failure;
        }).join());
        assertEquals(3, calls.get());
    }

    @Test
    void otherFailuresAreNotTriedAgain() {
        lenient().when(limits.retries(JobType.TEST_ECHO)).thenReturn(2);
        AtomicInteger calls = new AtomicInteger();
        execute((payload, context) -> {
            calls.incrementAndGet();
            throw new IllegalStateException("a bug stays a bug");
        }).join();
        assertEquals(1, calls.get());
    }

    @Test
    void aCancelledJobIsNotTriedAgain() {
        when(limits.retries(JobType.TEST_ECHO)).thenReturn(2);
        AtomicInteger calls = new AtomicInteger();
        assertTrue(execute((payload, context) -> {
            calls.incrementAndGet();
            cancel();
            worker.requestCancel(id);
            return JobResult.failure("ENGINE_UNAVAILABLE", "down");
        }).isCancelled());
        assertEquals(1, calls.get());
        assertEquals(JobStatus.CANCELLED, job.status());
    }

    /** The handler notices it, but its late event and its late result do not count. */
    @Test
    void aJobThatTakesTooLongFails() {
        when(limits.timeout(JobType.TEST_ECHO)).thenReturn(Optional.of(Duration.ofMillis(50)));
        JobResult result = execute((payload, context) -> {
            while (!context.isCancellationRequested()) {
                Thread.sleep(5);
            }
            context.emit(JobEvent.of(NOW, null, "LATE", null));
            return JobResult.success("late");
        }).orTimeout(10, TimeUnit.SECONDS).join();
        assertEquals(JobResult.failure("UPSTREAM_TIMEOUT",
                "The job took longer than PT0.05S (stackflow.jobs.timeout.TEST_ECHO)"), result);
        assertEquals(JobStatus.FAILED, job.status());
        verify(jobs, never()).appendEvent(any(), any());
        verify(jobs).saveResult(id, result);
    }

    @Test
    void aJobInTimeIsNotTouched() throws Exception {
        when(limits.timeout(JobType.TEST_ECHO)).thenReturn(Optional.of(Duration.ofMillis(200)));
        assertTrue(execute((payload, context) -> JobResult.success(null)).join().success());
        Thread.sleep(300);
        assertEquals(JobStatus.COMPLETED, job.status());
        verify(jobs).saveResult(any(), any());
    }

    @Test
    void aTypeWithoutHandlerFailsTheJob() {
        worker = new WorkerServiceBean(List.of(), new JobLifecycleBean(jobs, id -> { }), limits, in("parallel"), in("serial"));
        JobResult result = worker.execute(id).join();
        assertEquals("CAPABILITY_NOT_SUPPORTED", result.errorCode());
        assertEquals("This server cannot run jobs of type TEST_ECHO", result.errorMessage());
        assertEquals(JobStatus.FAILED, job.status());
    }

    @Test
    void aHandlerThatStopsIsCancelled() {
        CompletableFuture<JobResult> future = execute((payload, context) -> {
            assertFalse(context.isCancellationRequested());
            cancel();
            assertTrue(worker.requestCancel(id));
            assertTrue(context.isCancellationRequested());
            throw new InterruptedException("stopped");
        });
        assertTrue(future.isCancelled());
        assertEquals(JobStatus.CANCELLED, job.status());
        verify(jobs, never()).saveResult(any(), any());
    }

    @Test
    void workThatNeverAsksKeepsItsResult() {
        CompletableFuture<JobResult> future = execute((payload, context) -> {
            cancel();
            worker.requestCancel(id);
            return JobResult.success(1);
        });
        assertEquals(JobResult.success(1), future.join());
        assertEquals(JobStatus.COMPLETED, job.status());
    }

    /** Cancelled after the start was stored, but before the worker knew the job as running. */
    @Test
    void anEarlyCancellationIsNotLost() {
        lenient().when(jobs.updateStatus(eq(id), eq(JobStatus.RUNNING), any())).thenAnswer(call -> {
            job = job.transitionTo(JobStatus.RUNNING, NOW);
            return true;
        });
        lenient().when(jobs.find(id)).thenAnswer(call -> {
            Job found = job;
            if (job.status() == JobStatus.RUNNING) {
                cancel();
            }
            return Optional.of(found);
        });
        assertTrue(execute((payload, context) -> {
            assertTrue(context.isCancellationRequested());
            return JobResult.success(null);
        }).isCancelled());
        assertEquals(JobStatus.CANCELLED, job.status());
    }

    @Test
    void onlyAWaitingJobStarts() {
        Work mustNotRun = (payload, context) -> {
            throw new AssertionError("must not run");
        };
        job = job.transitionTo(JobStatus.CANCELLED, NOW);
        assertTrue(execute(mustNotRun).isCancelled());

        job = Job.create(JobType.TEST_ECHO, Map.of(), null, null, NOW).transitionTo(JobStatus.RUNNING, NOW);
        assertInstanceOf(ConflictException.class,
                assertThrows(CompletionException.class, execute(mustNotRun)::join).getCause());
        assertEquals(JobStatus.RUNNING, job.status());

        lenient().when(jobs.find(id)).thenReturn(Optional.empty());
        assertInstanceOf(NotFoundException.class,
                assertThrows(CompletionException.class, execute(mustNotRun)::join).getCause());
    }

    @Test
    void twoHandlersForOneTypeAreAMistake() {
        JobHandler handler = handler((payload, context) -> null);
        JobLifecycleBean lifecycle = new JobLifecycleBean(jobs, id -> { });
        assertThrows(IllegalStateException.class,
                () -> new WorkerServiceBean(List.of(handler, handler), lifecycle, limits, in("parallel"), in("serial")));
    }

    private Job waitingAgain() {
        return new Job(id, JobType.TEST_ECHO, JobStatus.PENDING, Map.of(), null, null, null, NOW, null, null);
    }

    private Executor in(String name) {
        return work -> {
            usedLanes.add(name);
            work.run();
        };
    }

    private void cancel() {
        job = job.transitionTo(JobStatus.CANCELLING, NOW);
    }

    @Test
    void aWrongRequestSaysWhatIsWrong() {
        assertEquals("Request is invalid: params.k must be a number; data is too short", WorkerServiceBean.reason(
                new ValidationFailedException("Request is invalid", List.of(
                        new ErrorDetail("params.k", "must be a number"),
                        new ErrorDetail("data", "is too short")))));
        assertEquals("steps[0] fft: too short", WorkerServiceBean.reason(
                new ValidationFailedException("steps[0] fft: too short",
                        List.of(new ErrorDetail("data", "too short")))));
    }
}
