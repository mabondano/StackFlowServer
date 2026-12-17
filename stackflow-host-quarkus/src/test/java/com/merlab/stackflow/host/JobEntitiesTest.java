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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.security.UserService;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.JobEvents;
import com.merlab.stackflow.storage.entity.JobQueue;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * {@link JobQueue} and {@link JobEvents} (D2.1) on stackflowdb_test. Every test runs in a transaction that is rolled back:
 * nothing stays in the database.
 */
@QuarkusTest
class JobEntitiesTest {

    private static final Instant CREATED = Instant.parse("2026-07-10T12:00:00Z");

    @Inject
    EntityManager em;

    @Inject
    UserDao users;

    @Inject
    UserService userService;

    private JobQueue stored() {
        return stored(null);
    }

    private JobQueue stored(Users owner) {
        JobQueue job = new JobQueue();
        job.setId(UUID.randomUUID().toString());
        job.setType("TEST_ECHO");
        job.setStatus("PENDING");
        job.setPayloadJson("{\"text\":\"hola ñ €\"}");
        job.setCorrelationId("c0ffee");
        job.setCreatedBy(owner);
        job.setCreatedAt(CREATED);
        em.persist(job);
        em.flush();
        return job;
    }

    @Test
    @TestTransaction
    void aJobAndItsEventsAreStored() {
        JobQueue job = stored();
        job.setStatus("RUNNING");
        job.setStartedAt(CREATED.plusSeconds(1));
        em.persist(new JobEvents(job, 1, CREATED.plusSeconds(2), "fft", "COMPLETED", "1024 samples"));
        em.flush();
        em.clear();

        JobQueue read = em.find(JobQueue.class, job.getId());
        assertEquals("RUNNING", read.getStatus());
        assertEquals("{\"text\":\"hola ñ €\"}", read.getPayloadJson());
        assertEquals(CREATED, read.getCreatedAt());
        assertEquals(CREATED.plusSeconds(1), read.getStartedAt());
        assertEquals(1, read.getVersion(), "one change after the insert");
        assertEquals(0, read.getEventSeq());
        JobEvents event = em.createQuery("SELECT e FROM JobEvents e WHERE e.job = :job", JobEvents.class)
                .setParameter("job", read).getSingleResult();
        assertEquals(1, event.getSeq());
        assertEquals(CREATED.plusSeconds(2), event.getTs());
        assertEquals("2026-07-10 12:00:00.000", em.createNativeQuery(
                "SELECT CAST(created_at AS CHAR) FROM job_queue WHERE id = :id", String.class)
                .setParameter("id", job.getId()).getSingleResult(), "the column holds UTC, also in summer");
    }

    /** Decided with the user, 10.12.2026: the jobs of a deleted user stay, without an owner. */
    @Test
    @TestTransaction
    void theJobStaysWhenItsUserIsDeleted() {
        Users user = new Users(null, "job-owner-check", "job-owner-check@merlab.local", "x".repeat(60));
        users.save(user);
        JobQueue job = stored(user);
        em.clear();
        assertEquals(user, em.find(JobQueue.class, job.getId()).getCreatedBy());
        em.clear();

        userService.deleteUser("admin", user.getId());
        em.flush();
        em.clear();
        JobQueue read = em.find(JobQueue.class, job.getId());
        assertEquals("PENDING", read.getStatus());
        assertNull(read.getCreatedBy());
    }

    /** The worker finishes the job while somebody cancels it: the later change is refused. */
    @Test
    @TestTransaction
    void twoChangesAtOnceAreNoticed() {
        JobQueue job = stored();
        em.createNativeQuery("UPDATE job_queue SET status = 'CANCELLED', version = version + 1 WHERE id = :id")
                .setParameter("id", job.getId()).executeUpdate();
        job.setStatus("RUNNING");
        assertThrows(OptimisticLockException.class, () -> em.flush());
    }
}
