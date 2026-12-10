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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.JobRecoveryBean;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** {@code JobRecoveryBean} (D3.6) with jobs in stackflowdb_test as a stopped server leaves them; deleted afterwards. */
@QuarkusTest
class JobRecoveryTest {

    @Inject
    JobRecoveryBean recovery;

    @Inject
    JobQueueDao jobs;

    @Inject
    EntityManager em;

    private final List<JobId> created = new ArrayList<>();

    /** A job that went through these states, but that no thread knows. */
    private JobId left(JobStatus... states) {
        Job job = Job.create(JobType.TEST_ECHO, Map.of(), null, null, Instant.now());
        QuarkusTransaction.requiringNew().run(() -> jobs.save(job));
        created.add(job.id());
        for (JobStatus state : states) {
            assertTrue(jobs.updateStatus(job.id(), state, Instant.now()));
        }
        return job.id();
    }

    private JobStatus status(JobId id) {
        return jobs.find(id).orElseThrow().status();
    }

    @AfterEach
    void removeJobs() {
        QuarkusTransaction.requiringNew().run(() -> created.forEach(id -> {
            em.createQuery("DELETE FROM JobEvents e WHERE e.job.id = :id").setParameter("id", id.toString())
                    .executeUpdate();
            em.createQuery("DELETE FROM JobQueue j WHERE j.id = :id").setParameter("id", id.toString()).executeUpdate();
        }));
    }

    @Test
    void noJobIsLeftBehind() throws Exception {
        JobId running = left(JobStatus.RUNNING);
        JobId cancelling = left(JobStatus.RUNNING, JobStatus.CANCELLING);
        JobId waiting = left();
        JobId finished = left(JobStatus.RUNNING, JobStatus.COMPLETED);

        recovery.recoverOrphans();

        JobResult restart = JobResult.failure("SERVER_RESTART", "The server was restarted while the job was running");
        assertEquals(restart, jobs.result(running).orElseThrow());
        assertEquals(restart, jobs.result(cancelling).orElseThrow());
        assertTrue(jobs.find(running).orElseThrow().finishedAt() != null);
        assertEquals(JobStatus.COMPLETED, status(finished));
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (status(waiting) != JobStatus.COMPLETED) {
            assertTrue(System.nanoTime() < end, "still " + status(waiting));
            Thread.sleep(20);
        }
    }
}
