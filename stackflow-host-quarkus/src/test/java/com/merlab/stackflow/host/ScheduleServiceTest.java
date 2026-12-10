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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.job.Schedule;
import com.merlab.stackflow.jobs.OrchestratorService;
import com.merlab.stackflow.jobs.ScheduleService;
import com.merlab.stackflow.jobs.ScheduleService.Settings;
import com.merlab.stackflow.security.UserService;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.ScheduleDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.scheduler.Scheduler;
import io.quarkus.scheduler.Trigger;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link ScheduleService} (D6.3) with the real scheduler of Quarkus, database and jobs. */
@QuarkusTest
class ScheduleServiceTest {

    private static final String OWNER = "schedule-service-owner";
    private static final String CRON = "0 8 * * *";

    @Inject
    ScheduleService service;

    @Inject
    ScheduleDao schedules;

    @Inject
    Scheduler scheduler;

    @Inject
    OrchestratorService orchestrator;

    @Inject
    JobQueueDao jobs;

    @Inject
    UserDao users;

    @Inject
    UserService userService;

    @Inject
    EntityManager em;

    @BeforeEach
    void createUser() throws InterruptedException {
        deleteEverything();
        users.save(new Users(null, OWNER, OWNER + "@merlab.local", "x".repeat(60)));
    }

    @AfterEach
    void deleteEverything() throws InterruptedException {
        for (Schedule schedule : service.list(OWNER, false)) {
            service.delete(OWNER, false, schedule.id());
        }
        List<JobId> ids = ownJobs().stream().map(Job::id).toList();
        ids.forEach(orchestrator::cancel);
        for (JobId id : ids) {
            waitForEnd(id);
        }
        List<String> texts = ids.stream().map(JobId::toString).toList();
        QuarkusTransaction.requiringNew().run(() -> {
            em.createQuery("DELETE FROM JobEvents e WHERE e.job.id IN :ids").setParameter("ids", texts).executeUpdate();
            em.createQuery("DELETE FROM JobQueue j WHERE j.id IN :ids").setParameter("ids", texts).executeUpdate();
        });
        Users user = users.findByUsername(OWNER);
        if (user != null) {
            userService.deleteUser("admin", user.getId());
        }
    }

    private List<Job> ownJobs() {
        return jobs.list(new JobQuery(null, null, OWNER, 0, 200));
    }

    private void waitForEnd(JobId id) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (!jobs.find(id).orElseThrow().status().isFinal()) {
            assertTrue(System.nanoTime() < end, "the job does not end");
            Thread.sleep(20);
        }
    }

    private static Settings settings(String cron, Map<String, Object> payload, boolean enabled) {
        return new Settings("Every morning", cron, JobType.TEST_ECHO, payload, enabled);
    }

    private Trigger timer(Schedule schedule) {
        return scheduler.getScheduledJob(QuarkusScheduleTimers.identity(schedule.id()));
    }

    @Test
    void theTimerFollowsTheSchedule() {
        assertTrue(scheduler.isRunning());
        Schedule schedule = service.create(OWNER, settings(CRON, null, true));
        assertEquals(schedule.nextFireAt(), timer(schedule).getNextFireTime(), "both count the same way");

        Schedule changed = service.update(OWNER, false, schedule.id(), settings("30 6 * * 1-5", null, true));
        assertNotEquals(schedule.nextFireAt(), changed.nextFireAt());
        assertEquals(changed.nextFireAt(), timer(schedule).getNextFireTime());

        assertNull(service.setEnabled(OWNER, false, schedule.id(), false).nextFireAt());
        assertNull(timer(schedule));
        assertEquals(changed.nextFireAt(), service.setEnabled(OWNER, false, schedule.id(), true).nextFireAt());
        assertNotNull(timer(schedule));

        service.delete(OWNER, false, schedule.id());
        assertNull(timer(schedule));
    }

    @Test
    void itStartsAJobOfItsOwnerButNeverTwoAtOnce() throws Exception {
        Schedule schedule = service.create(OWNER, settings(CRON, Map.of("endless", true), true));
        service.run(schedule.id());
        Schedule fired = service.get(OWNER, false, schedule.id());
        Job job = jobs.find(fired.lastJobId()).orElseThrow();
        assertEquals(OWNER, job.createdBy());
        assertEquals(Map.of("endless", true), job.payload());
        assertNotNull(fired.lastFireAt());
        assertEquals(schedule.nextFireAt(), fired.nextFireAt());

        service.run(schedule.id());
        assertEquals(1, ownJobs().size(), "the first one is still running");
        orchestrator.cancel(job.id());
        waitForEnd(job.id());
        assertEquals(JobStatus.CANCELLED, jobs.find(job.id()).orElseThrow().status());
        service.run(schedule.id());
        assertEquals(2, ownJobs().size());
    }

    /** Like a start of the server: the row is there, its timer is not, and its next time has passed. */
    @Test
    void theTimersComeBackAtStart() {
        long id = schedules.save(new Schedule(null, "Every morning", CRON, JobType.TEST_ECHO, null, true, OWNER, null, null,
                Instant.parse("2026-01-01T07:00:00Z"), Instant.now()));
        service.startTimers();
        Schedule schedule = service.get(OWNER, false, id);
        assertTrue(schedule.nextFireAt().isAfter(Instant.now()));
        assertEquals(schedule.nextFireAt(), timer(schedule).getNextFireTime());
        assertEquals(0, ownJobs().size(), "what was missed is not made up for");
    }

    @Test
    void theTimerOfADeletedUserRemovesItself() {
        Schedule schedule = service.create(OWNER, settings(CRON, null, true));
        userService.deleteUser("admin", users.findByUsername(OWNER).getId());
        assertNotNull(timer(schedule));
        service.run(schedule.id());
        assertNull(timer(schedule));
        assertFalse(schedules.find(schedule.id()).isPresent());
    }
}
