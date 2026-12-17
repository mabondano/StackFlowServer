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

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.LongStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@code JobQueueDaoBean} (D2.2) on stackflowdb_test. Every call has its own transaction, as in the running server; the
 * jobs of the test user are deleted afterwards.
 */
@QuarkusTest
class JobQueueDaoTest {

    private static final String USER = "job-dao-check";
    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    @Inject
    JobQueueDao jobs;

    @Inject
    UserDao users;

    @Inject
    EntityManager em;

    @BeforeEach
    void createUser() {
        removeTestData();
        QuarkusTransaction.requiringNew().run(
                () -> users.save(new Users(null, USER, USER + "@merlab.local", "x".repeat(60))));
    }

    @AfterEach
    void removeTestData() {
        QuarkusTransaction.requiringNew().run(() -> {
            em.createQuery("DELETE FROM JobEvents e WHERE e.job.id IN "
                    + "(SELECT j.id FROM JobQueue j WHERE j.createdBy.username = :u)").setParameter("u", USER).executeUpdate();
            em.createQuery("DELETE FROM JobQueue j WHERE j.createdBy.id IN "
                    + "(SELECT u.id FROM Users u WHERE u.username = :u)").setParameter("u", USER).executeUpdate();
            em.createQuery("DELETE FROM Users u WHERE u.username = :u").setParameter("u", USER).executeUpdate();
        });
    }

    private Job stored(JobType type, Instant createdAt) {
        Job job = Job.create(type, Map.of("text", "hola"), "c0ffee", USER, createdAt);
        jobs.save(job);
        return job;
    }

    private static JobQuery query(JobType type, JobStatus status, int offset, int limit) {
        return new JobQuery(type, status, USER, offset, limit);
    }

    @Test
    void aJobComesBackAsItWas() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("text", "hola ñ €");
        payload.put("nothing", null);
        payload.put("params", Map.of("k", 3, "tolerance", 0.5, "columns", List.of("open", "close")));
        Job job = Job.create(JobType.ML_ALGORITHM, payload, "c0ffee", USER, NOW).withEngineRunId("run-7");
        jobs.save(job);
        assertEquals(job, jobs.find(job.id()).orElseThrow());
        assertTrue(jobs.find(JobId.create()).isEmpty());
    }

    @Test
    void theListHasFiltersAndPages() {
        Job first = stored(JobType.TEST_ECHO, NOW);
        Job second = stored(JobType.ML_ALGORITHM, NOW.plusMillis(1));
        Job third = stored(JobType.TEST_ECHO, NOW.plusMillis(2));
        jobs.updateStatus(first.id(), JobStatus.RUNNING, NOW.plusSeconds(3));

        assertEquals(List.of(third, second), jobs.list(query(null, JobStatus.PENDING, 0, 50)));
        assertEquals(List.of(second), jobs.list(query(JobType.ML_ALGORITHM, null, 0, 50)));
        assertEquals(List.of(second), jobs.list(query(null, null, 1, 1)), "the newest first, also within a second");
        assertEquals(3, jobs.count(query(null, null, 1, 1)));
        assertEquals(List.of(first.id()), jobs.findByStatus(JobStatus.RUNNING).stream().map(Job::id)
                .filter(first.id()::equals).toList());
    }

    @Test
    void onlyAllowedChangesOfTheState() {
        JobId id = stored(JobType.TEST_ECHO, NOW).id();
        assertFalse(jobs.updateStatus(id, JobStatus.COMPLETED, NOW.plusSeconds(1)), "it has not started");
        assertTrue(jobs.updateStatus(id, JobStatus.RUNNING, NOW.plusSeconds(2)));
        assertTrue(jobs.updateStatus(id, JobStatus.COMPLETED, NOW.plusSeconds(9)));
        assertFalse(jobs.updateStatus(id, JobStatus.CANCELLING, NOW.plusSeconds(10)), "too late");
        Job job = jobs.find(id).orElseThrow();
        assertEquals(JobStatus.COMPLETED, job.status());
        assertEquals(NOW.plusSeconds(2), job.startedAt());
        assertEquals(NOW.plusSeconds(9), job.finishedAt());
        assertThrows(NotFoundException.class, () -> jobs.updateStatus(JobId.create(), JobStatus.RUNNING, NOW));
    }

    @Test
    void theResultExistsOnlyAtTheEnd() {
        JobId good = stored(JobType.TEST_ECHO, NOW).id();
        jobs.updateStatus(good, JobStatus.RUNNING, NOW);
        assertTrue(jobs.result(good).isEmpty());
        jobs.saveResult(good, JobResult.success(Map.of("echo", "hola", "at", NOW)));
        jobs.updateStatus(good, JobStatus.COMPLETED, NOW);
        assertEquals(JobResult.success(Map.of("echo", "hola", "at", "2026-12-10T12:00:00Z")),
                jobs.result(good).orElseThrow());

        JobId bad = stored(JobType.TEST_ECHO, NOW).id();
        jobs.updateStatus(bad, JobStatus.RUNNING, NOW);
        jobs.saveResult(bad, JobResult.failure("UPSTREAM_TIMEOUT", "m".repeat(2000)));
        jobs.updateStatus(bad, JobStatus.FAILED, NOW);
        assertEquals(JobResult.failure("UPSTREAM_TIMEOUT", "m".repeat(1024)), jobs.result(bad).orElseThrow());

        JobId cancelled = stored(JobType.TEST_ECHO, NOW).id();
        jobs.updateStatus(cancelled, JobStatus.CANCELLED, NOW);
        assertTrue(jobs.result(cancelled).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> jobs.saveResult(good, JobResult.success(new Object())));
    }

    @Test
    void eventsAreNumberedAndLongTextsAreCut() {
        JobId id = stored(JobType.TEST_ECHO, NOW).id();
        assertEquals(1, jobs.appendEvent(id, JobEvent.of(NOW, "fft", "STARTED", null)));
        assertEquals(2, jobs.appendEvent(id,
                JobEvent.of(NOW, "n".repeat(200), "s".repeat(50), "m".repeat(3000))));
        assertEquals(List.of(new JobEvent(1, NOW, "fft", "STARTED", null),
                new JobEvent(2, NOW, "n".repeat(128), "s".repeat(32), "m".repeat(2048))), jobs.events(id, 0));
        assertEquals(List.of(2L), jobs.events(id, 1).stream().map(JobEvent::sequence).toList());
        assertNull(jobs.events(id, 0).get(0).message());
        assertThrows(NotFoundException.class,
                () -> jobs.appendEvent(JobId.create(), JobEvent.of(NOW, null, "STARTED", null)));
    }

    /** Four threads report progress while another one changes the state: no number is lost or given twice. */
    @Test
    void manyThreadsAtOnce() throws Exception {
        JobId id = stored(JobType.TEST_ECHO, NOW).id();
        List<Callable<Boolean>> work = new ArrayList<>();
        for (int thread = 0; thread < 4; thread++) {
            work.add(() -> {
                for (int i = 0; i < 25; i++) {
                    jobs.appendEvent(id, JobEvent.of(NOW, "step", "RUNNING", null));
                }
                return true;
            });
        }
        work.add(() -> jobs.updateStatus(id, JobStatus.RUNNING, NOW));
        all(work);
        assertEquals(LongStream.rangeClosed(1, 100).boxed().toList(),
                jobs.events(id, 0).stream().map(JobEvent::sequence).toList());
        assertEquals(JobStatus.RUNNING, jobs.find(id).orElseThrow().status());
    }

    /** The job finishes while it is cancelled, five times at once: exactly one final state wins. */
    @Test
    void onlyOneFinalStateWins() throws Exception {
        JobId id = stored(JobType.TEST_ECHO, NOW).id();
        jobs.updateStatus(id, JobStatus.RUNNING, NOW);
        jobs.updateStatus(id, JobStatus.CANCELLING, NOW);
        List<Callable<Boolean>> work = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            JobStatus target = i % 2 == 0 ? JobStatus.COMPLETED : JobStatus.CANCELLED;
            work.add(() -> jobs.updateStatus(id, target, NOW));
        }
        assertEquals(1, all(work).stream().filter(changed -> changed).count());
    }

    private static List<Boolean> all(List<Callable<Boolean>> work) throws Exception {
        List<Boolean> results = new ArrayList<>();
        try (ExecutorService threads = Executors.newFixedThreadPool(work.size())) {
            for (Future<Boolean> future : threads.invokeAll(work)) {
                results.add(future.get());
            }
        }
        return results;
    }
}
