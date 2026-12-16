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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.WorkerService;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** {@code WorkerServiceBean} (D3.2) with the threads of Quarkus and stackflowdb_test; its jobs are deleted afterwards. */
@QuarkusTest
class WorkerTest {

    @Inject
    WorkerService worker;

    @Inject
    JobQueueDao jobs;

    @Inject
    EntityManager em;

    private final List<JobId> created = new ArrayList<>();

    private JobId stored(Map<String, Object> payload) {
        return stored(JobType.TEST_ECHO, payload);
    }

    private JobId stored(JobType type, Map<String, Object> payload) {
        Job job = Job.create(type, payload, "c0ffee", null, Instant.now());
        QuarkusTransaction.requiringNew().run(() -> jobs.save(job));
        created.add(job.id());
        return job.id();
    }

    @AfterEach
    void removeJobs() {
        QuarkusTransaction.requiringNew().run(() -> created.forEach(id -> {
            em.createQuery("DELETE FROM JobEvents e WHERE e.job.id = :id").setParameter("id", id.toString())
                    .executeUpdate();
            em.createQuery("DELETE FROM JobQueue j WHERE j.id = :id").setParameter("id", id.toString()).executeUpdate();
        }));
    }

    /** Started inside a transaction that is rolled back later: the job does not notice. */
    @Test
    void theJobHasItsOwnThreadAndTransactions() throws Exception {
        JobId id = stored(Map.of());
        QuarkusTransaction.begin();
        JobResult result;
        try {
            result = worker.execute(id).get(20, TimeUnit.SECONDS);
        } finally {
            QuarkusTransaction.rollback();
        }
        Map<?, ?> seen = (Map<?, ?>) result.value();
        assertNotEquals(Thread.currentThread().getName(), seen.get("thread"));
        assertEquals(false, seen.get("transaction"), "the handler runs without a transaction");
        assertEquals("c0ffee", seen.get("correlationId"));
        assertEquals(true, seen.get("classLoader"), "libraries find the classes of the server");

        Job job = jobs.find(id).orElseThrow();
        assertEquals(JobStatus.COMPLETED, job.status());
        assertTrue(job.startedAt() != null && job.finishedAt() != null);
        assertEquals(result, jobs.result(id).orElseThrow());
        assertEquals(List.of("STARTED"), jobs.events(id, 0).stream().map(JobEvent::status).toList());
    }

    /** The first one runs, the others wait as {@code PENDING}. */
    @Test
    void jobsOfTheSerialLaneRunOneAfterTheOther() throws Exception {
        List<CompletableFuture<JobResult>> results = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            results.add(worker.execute(stored(JobType.POST_PROCESS, Map.of())));
        }
        assertEquals(JobStatus.PENDING, jobs.find(created.get(2)).orElseThrow().status());
        for (CompletableFuture<JobResult> result : results) {
            assertEquals(Map.of("atOnce", 1, "thread", "stackflow-serial", "classLoader", true),
                    result.get(20, TimeUnit.SECONDS).value());
        }
    }

    @Test
    void aRunningJobIsCancelled() throws Exception {
        JobId id = stored(Map.of("endless", true));
        CompletableFuture<JobResult> future = worker.execute(id);
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (jobs.events(id, 0).isEmpty()) {
            assertTrue(System.nanoTime() < end, "the progress is visible while the job runs");
            Thread.sleep(20);
        }
        assertTrue(jobs.updateStatus(id, JobStatus.CANCELLING, Instant.now()));
        assertTrue(worker.requestCancel(id));
        assertThrows(CancellationException.class, () -> future.get(20, TimeUnit.SECONDS));
        assertEquals(JobStatus.CANCELLED, jobs.find(id).orElseThrow().status());
        assertTrue(jobs.result(id).isEmpty());
    }
}
