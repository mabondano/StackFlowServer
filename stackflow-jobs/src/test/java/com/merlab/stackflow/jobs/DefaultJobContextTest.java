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
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

/** {@link DefaultJobContext} (D3.1), also with a real {@link JobHandler} in another thread. */
class DefaultJobContextTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    /** Works without end until somebody cancels it. */
    private static final class EndlessHandler implements JobHandler {

        private final CountDownLatch started = new CountDownLatch(1);

        @Override
        public JobType type() {
            return JobType.TEST_ECHO;
        }

        @Override
        public ExecutionLane lane() {
            return ExecutionLane.PARALLEL;
        }

        @Override
        public JobResult execute(Map<String, Object> payload, JobContext context) {
            context.emit(JobEvent.of(NOW, "loop", "STARTED", null));
            started.countDown();
            while (!context.isCancellationRequested()) {
                Thread.onSpinWait();
            }
            return JobResult.success(null);
        }
    }

    @Test
    void theContextKnowsItsJobAndPassesTheEventsOn() {
        JobId id = JobId.create();
        List<JobEvent> events = new ArrayList<>();
        DefaultJobContext context = new DefaultJobContext(id, "c0ffee", "anna", events::add);
        assertEquals("anna", context.username());
        JobEvent event = JobEvent.of(NOW, "fft", "COMPLETED", "1024 samples");
        context.emit(event);
        assertEquals(id, context.jobId());
        assertEquals("c0ffee", context.correlationId());
        assertEquals(List.of(event), events);
        assertThrows(NullPointerException.class, () -> context.emit(null));
    }

    @Test
    void aRunningHandlerSeesTheCancellation() {
        EndlessHandler handler = new EndlessHandler();
        DefaultJobContext context = new DefaultJobContext(JobId.create(), null, "anna", event -> { });
        assertFalse(context.isCancellationRequested());
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            try (ExecutorService thread = Executors.newSingleThreadExecutor()) {
                Future<JobResult> result = thread.submit(() -> handler.execute(Map.of(), context));
                handler.started.await();
                context.requestCancel();
                context.requestCancel();
                assertTrue(result.get().success());
            }
        });
        assertTrue(context.isCancellationRequested());
    }
}
