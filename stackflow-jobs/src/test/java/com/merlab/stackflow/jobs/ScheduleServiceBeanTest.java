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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.job.Schedule;
import com.merlab.stackflow.jobs.ScheduleService.Settings;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.ScheduleDao;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** {@link ScheduleServiceBean} (D6.3). */
class ScheduleServiceBeanTest {

    private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");
    private static final String CRON = "0 8 * * *";
    private static final Map<String, Object> PAYLOAD = Map.of("text", "good morning");
    private static final Logger LOG = Logger.getLogger(ScheduleServiceBean.class.getName());

    private final ScheduleDao schedules = mock(ScheduleDao.class);
    private final JobQueueDao jobs = mock(JobQueueDao.class);
    private final WorkerService worker = mock(WorkerService.class);
    private final OrchestratorService orchestrator = mock(OrchestratorService.class);
    private final ScheduleTimers timers = mock(ScheduleTimers.class);
    private final ScheduleServiceBean service = new ScheduleServiceBean(schedules, jobs, worker, orchestrator, timers);

    @BeforeEach
    void silence() {
        LOG.setLevel(Level.OFF); // some tests provoke errors on purpose
    }

    @AfterEach
    void logAgain() {
        LOG.setLevel(null);
    }

    private Schedule stored(long id, boolean enabled, JobId lastJob) {
        Schedule schedule = new Schedule(id, "Every morning", CRON, JobType.TEST_ECHO, PAYLOAD, enabled, "ana", lastJob,
                null, null, NOW);
        when(schedules.find(id)).thenReturn(Optional.of(schedule));
        return schedule;
    }

    private static Settings settings(String cron, boolean enabled) {
        return new Settings("Every morning", cron, JobType.TEST_ECHO, PAYLOAD, enabled);
    }

    @Test
    void aNewScheduleGetsItsTimer() {
        when(schedules.save(any())).thenReturn(7L);
        stored(7, true, null);
        assertEquals(7L, service.create("ana", settings(CRON, true)).id());
        ArgumentCaptor<Schedule> saved = ArgumentCaptor.forClass(Schedule.class);
        verify(schedules).save(saved.capture());
        assertEquals("ana", saved.getValue().createdBy());
        assertTrue(saved.getValue().nextFireAt().isAfter(Instant.now()));
        verify(worker).validate(JobType.TEST_ECHO, PAYLOAD);

        ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
        verify(timers).set(eq(7L), eq(CRON), task.capture());
        JobId job = JobId.create();
        when(orchestrator.scheduleJob(JobType.TEST_ECHO, PAYLOAD, "schedule-7", "ana")).thenReturn(job);
        task.getValue().run();
        verify(schedules).fired(eq(7L), eq(job), any(), any());
    }

    @Test
    void wrongSettingsAreNotStored() {
        assertThrows(ValidationFailedException.class, () -> service.create("ana", settings("0 24 * * *", true)));
        doThrow(new CapabilityNotSupportedException("off")).when(worker).validate(any(), any());
        assertThrows(CapabilityNotSupportedException.class, () -> service.create("ana", settings(CRON, true)));
        verifyNoInteractions(schedules, timers);
    }

    @Test
    void pauseAndResume() {
        Schedule active = stored(7, true, null);
        Schedule paused = new Schedule(7L, active.name(), CRON, JobType.TEST_ECHO, PAYLOAD, false, "ana", null, null, null,
                NOW);
        when(schedules.find(7)).thenReturn(Optional.of(active), Optional.of(active), Optional.of(paused));
        assertFalse(service.setEnabled("ana", false, 7, false).enabled());
        ArgumentCaptor<Schedule> change = ArgumentCaptor.forClass(Schedule.class);
        verify(schedules).update(change.capture());
        assertFalse(change.getValue().enabled());
        assertNull(change.getValue().nextFireAt());
        assertEquals(PAYLOAD, change.getValue().payload());
        verify(timers).remove(7);

        when(schedules.find(7)).thenReturn(Optional.of(paused), Optional.of(paused), Optional.of(active));
        assertTrue(service.setEnabled("ana", false, 7, true).enabled());
        verify(timers).set(eq(7L), eq(CRON), any());
    }

    @Test
    void deletingRemovesTheTimer() {
        Schedule active = stored(7, true, null);
        when(schedules.find(7)).thenReturn(Optional.of(active), Optional.empty());
        service.delete("ana", false, 7);
        verify(schedules).delete(7);
        verify(timers).remove(7);
    }

    @Test
    void onlyTheOwnerAndAnAdminSeeIt() {
        Schedule schedule = stored(7, true, null);
        assertEquals(schedule, service.get("ana", false, 7));
        assertEquals(schedule, service.get("root", true, 7));
        assertThrows(NotFoundException.class, () -> service.get("eve", false, 7));
        assertThrows(NotFoundException.class, () -> service.get("ana", false, 8));
        assertThrows(NotFoundException.class, () -> service.update("eve", false, 7, settings(CRON, true)));
        assertThrows(NotFoundException.class, () -> service.setEnabled("eve", false, 7, false));
        assertThrows(NotFoundException.class, () -> service.delete("eve", false, 7));
        verify(schedules, never()).update(any());
        verify(schedules, never()).delete(anyLong());

        service.list("ana", false);
        verify(schedules).list("ana");
        service.list("root", true);
        verify(schedules).list(null);
    }

    @Test
    void itIsSkippedWhileTheLastJobIsNotFinished() {
        Job last = Job.create(JobType.TEST_ECHO, PAYLOAD, null, "ana", NOW);
        stored(7, true, last.id());
        for (JobStatus status : List.of(JobStatus.PENDING, JobStatus.RUNNING)) {
            Job now = status == JobStatus.PENDING ? last : last.transitionTo(status, NOW);
            when(jobs.find(last.id())).thenReturn(Optional.of(now));
            service.run(7);
        }
        verifyNoInteractions(orchestrator);
        verify(schedules, times(2)).setNextFireAt(eq(7L), any());

        when(jobs.find(last.id())).thenReturn(Optional.of(last.transitionTo(JobStatus.RUNNING, NOW)
                .transitionTo(JobStatus.COMPLETED, NOW)));
        service.run(7);
        verify(orchestrator).scheduleJob(any(), any(), any(), any());
    }

    /** Its user was deleted, and the database deleted the schedule: the timer does not know it. */
    @Test
    void aTimerWithoutItsScheduleIsRemoved() {
        when(schedules.find(7)).thenReturn(Optional.empty());
        service.run(7);
        verify(timers).remove(7);
        stored(8, false, null);
        service.run(8);
        verify(timers).remove(8);
        verifyNoInteractions(orchestrator);
    }

    @Test
    void problemsDoNotStopTheTimer() {
        stored(7, true, null);
        when(orchestrator.scheduleJob(any(), any(), any(), any())).thenThrow(new CapabilityNotSupportedException("off"))
                .thenThrow(new IllegalStateException("broken"));
        service.run(7);
        verify(schedules).setNextFireAt(eq(7L), any());
        service.run(7);
        verify(schedules, never()).fired(anyLong(), any(), any(), any());
        verify(timers, never()).remove(anyLong());
    }

    @Test
    void theTimersAreSetAgainAtStart() {
        Schedule first = stored(1, true, null);
        Schedule second = stored(2, true, null);
        when(schedules.findEnabled()).thenReturn(List.of(first, second));
        doThrow(new IllegalStateException("broken")).when(timers).set(eq(1L), any(), any());
        service.startTimers();
        verify(schedules).setNextFireAt(eq(2L), any());
        verify(timers).set(eq(2L), eq(CRON), any());
        when(schedules.findEnabled()).thenThrow(new IllegalStateException("broken"));
        service.startTimers(); // the server starts all the same
    }
}
