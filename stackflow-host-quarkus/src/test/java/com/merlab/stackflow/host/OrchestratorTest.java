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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.OrchestratorService;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** {@code OrchestratorServiceBean} (D3.4) with real threads and stackflowdb_test; its jobs are deleted afterwards. */
@QuarkusTest
class OrchestratorTest {

    @Inject
    OrchestratorService orchestrator;

    @Inject
    JobQueueDao jobs;

    @Inject
    EntityManager em;

    private final List<JobId> created = new ArrayList<>();

    private JobId scheduled(JobType type, Map<String, Object> payload) {
        JobId id = orchestrator.scheduleJob(type, payload, "c0ffee", null);
        created.add(id);
        return id;
    }

    private JobStatus status(JobId id) {
        return jobs.find(id).orElseThrow().status();
    }

    private void waitFor(JobId id, JobStatus expected) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (status(id) != expected) {
            assertTrue(System.nanoTime() < end, "still " + status(id) + ", expected " + expected);
            Thread.sleep(20);
        }
    }

    @AfterEach
    void removeJobs() {
        QuarkusTransaction.requiringNew().run(() -> created.forEach(id -> {
            em.createQuery("DELETE FROM JobEvents e WHERE e.job.id = :id").setParameter("id", id.toString())
                    .executeUpdate();
            em.createQuery("DELETE FROM JobQueue j WHERE j.id = :id").setParameter("id", id.toString()).executeUpdate();
        }));
    }

    /** The job starts although the transaction of the caller is still open, and stays after its rollback. */
    @Test
    void aJobRunsIndependentlyOfTheCaller() throws Exception {
        QuarkusTransaction.begin();
        JobId id;
        try {
            id = scheduled(JobType.TEST_ECHO, null);
        } finally {
            QuarkusTransaction.rollback();
        }
        waitFor(id, JobStatus.COMPLETED);
        assertTrue(jobs.result(id).orElseThrow().success());
        assertFalse(orchestrator.cancel(id), "too late");
    }

    @Test
    void aRunningJobIsCancelled() throws Exception {
        JobId id = scheduled(JobType.TEST_ECHO, Map.of("endless", true));
        waitFor(id, JobStatus.RUNNING);
        assertTrue(orchestrator.cancel(id));
        assertTrue(orchestrator.cancel(id));
        waitFor(id, JobStatus.CANCELLED);
    }

    /** The setting counts at once; the job would never end by itself. */
    @Test
    void aJobThatTakesTooLongFails() throws Exception {
        String key = "stackflow.jobs.timeout.TEST_ECHO";
        System.setProperty(key, "PT1S");
        try {
            JobId id = scheduled(JobType.TEST_ECHO, Map.of("endless", true));
            waitFor(id, JobStatus.FAILED);
            assertEquals(JobResult.failure("UPSTREAM_TIMEOUT", "The job took longer than PT1S (" + key + ")"),
                    jobs.result(id).orElseThrow());
        } finally {
            System.clearProperty(key);
        }
    }

    @Test
    void aWaitingJobNeverStarts() throws Exception {
        JobId first = scheduled(JobType.POST_PROCESS, Map.of());
        JobId second = scheduled(JobType.POST_PROCESS, Map.of());
        assertTrue(orchestrator.cancel(second));
        assertEquals(JobStatus.CANCELLED, status(second));
        waitFor(first, JobStatus.COMPLETED);
        JobId third = scheduled(JobType.POST_PROCESS, Map.of());
        waitFor(third, JobStatus.COMPLETED); // the second one has had its turn
        assertEquals(JobStatus.CANCELLED, status(second));
        assertNull(jobs.find(second).orElseThrow().startedAt());
    }

    @Test
    void aWrongInputGivesNoJob() {
        JobQuery all = new JobQuery(null, null, null, 0, 1);
        long before = jobs.count(all);
        assertThrows(ValidationFailedException.class,
                () -> scheduled(JobType.TEST_ECHO, Map.of("wrong", true)));
        assertThrows(CapabilityNotSupportedException.class, () -> scheduled(JobType.MODELFORGE_TRAIN, Map.of()));
        assertEquals(before, jobs.count(all));
    }
}
