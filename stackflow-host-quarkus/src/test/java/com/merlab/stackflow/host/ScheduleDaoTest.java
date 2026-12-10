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
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.job.Schedule;
import com.merlab.stackflow.security.UserService;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.ScheduleDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link ScheduleDao} (D6.2) on stackflowdb_test. Every test runs in a transaction that is rolled back. */
@QuarkusTest
class ScheduleDaoTest {

    private static final Instant CREATED = Instant.parse("2026-07-10T12:00:00Z");
    private static final Instant NEXT = Instant.parse("2026-07-11T06:00:00Z");
    private static final Map<String, Object> PAYLOAD = Map.of("text", "hola ñ €", "seconds", 2);

    @Inject
    ScheduleDao schedules;

    @Inject
    JobQueueDao jobs;

    @Inject
    UserDao users;

    @Inject
    UserService userService;

    @Inject
    EntityManager em;

    private Users user(String name) {
        Users user = new Users(null, name, name + "@merlab.local", "x".repeat(60));
        users.save(user);
        return user;
    }

    private long stored(String owner, String name, boolean enabled) {
        long id = schedules.save(new Schedule(null, name, "0 8 * * *", JobType.TEST_ECHO, PAYLOAD, enabled, owner, null,
                null, enabled ? NEXT : null, CREATED));
        clear();
        return id;
    }

    private void clear() {
        em.flush();
        em.clear();
    }

    @Test
    @TestTransaction
    void aScheduleIsStoredAndChanged() {
        user("schedule-owner");
        long id = stored("schedule-owner", "Every morning", true);
        assertEquals(new Schedule(id, "Every morning", "0 8 * * *", JobType.TEST_ECHO, PAYLOAD, true, "schedule-owner", null,
                null, NEXT, CREATED), schedules.find(id).orElseThrow());

        Schedule paused = new Schedule(id, "At night", "30 2 * * *", JobType.ML_PIPELINE, null, false, "somebody else",
                null, null, null, CREATED.plusSeconds(9));
        assertTrue(schedules.update(paused));
        clear();
        assertEquals(new Schedule(id, "At night", "30 2 * * *", JobType.ML_PIPELINE, Map.of(), false, "schedule-owner",
                null, null, null, CREATED), schedules.find(id).orElseThrow(), "owner and creation time do not change");
    }

    @Test
    @TestTransaction
    void itRemembersTheLastJob() {
        user("schedule-owner");
        long id = stored("schedule-owner", "Every morning", true);
        Job job = Job.create(JobType.TEST_ECHO, PAYLOAD, "c0ffee", "schedule-owner", CREATED);
        jobs.save(job);
        assertTrue(schedules.fired(id, job.id(), NEXT, NEXT.plusSeconds(86400)));
        clear();
        Schedule read = schedules.find(id).orElseThrow();
        assertEquals(job.id(), read.lastJobId());
        assertEquals(NEXT, read.lastFireAt());
        assertEquals(NEXT.plusSeconds(86400), read.nextFireAt());
        assertEquals("Every morning", read.name());

        assertTrue(schedules.delete(id));
        clear();
        assertTrue(schedules.find(id).isEmpty());
        assertTrue(jobs.find(job.id()).isPresent(), "its job stays");
        assertFalse(schedules.delete(id));
        assertFalse(schedules.update(read));
        assertFalse(schedules.fired(id, job.id(), NEXT, NEXT));
    }

    @Test
    @TestTransaction
    void lists() {
        user("schedule-owner");
        user("schedule-other");
        long b = stored("schedule-owner", "B", true);
        long a = stored("schedule-owner", "A", false);
        long c = stored("schedule-other", "C", true);
        assertEquals(List.of(a, b), schedules.list("schedule-owner").stream().map(Schedule::id).toList());
        assertTrue(schedules.list(null).stream().map(Schedule::id).toList().containsAll(List.of(a, b, c)));
        List<Long> enabled = schedules.findEnabled().stream().map(Schedule::id).toList();
        assertTrue(enabled.containsAll(List.of(b, c)));
        assertFalse(enabled.contains(a));
    }

    /** Decided with the user, 11.12.2026: the schedules of a deleted user are deleted, the jobs they started stay. */
    @Test
    @TestTransaction
    void theSchedulesOfADeletedUserGoToo() {
        Users owner = user("schedule-owner");
        user("schedule-other");
        long id = stored("schedule-owner", "Every morning", true);
        long other = stored("schedule-other", "Every morning", true);
        Job job = Job.create(JobType.TEST_ECHO, PAYLOAD, "c0ffee", "schedule-owner", CREATED);
        jobs.save(job);
        schedules.fired(id, job.id(), NEXT, NEXT);
        clear();

        userService.deleteUser("admin", owner.getId());
        clear();
        assertTrue(schedules.find(id).isEmpty());
        assertTrue(schedules.find(other).isPresent());
        assertNull(jobs.find(job.id()).orElseThrow().createdBy());
    }

    @Test
    @TestTransaction
    void aScheduleNeedsAUser() {
        assertThrows(NotFoundException.class, () -> stored("schedule-nobody", "Every morning", true));
    }
}
