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

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.Schedule;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.ScheduleDao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** {@link ScheduleService}. The table decides; a timer only says when to look at it. */
@ApplicationScoped
public class ScheduleServiceBean implements ScheduleService {

    private static final Logger LOG = Logger.getLogger(ScheduleServiceBean.class.getName());

    private final ScheduleDao schedules;
    private final JobQueueDao jobs;
    private final WorkerService worker;
    private final OrchestratorService orchestrator;
    private final ScheduleTimers timers;

    /** Two changes at the same moment set the timer one after the other. */
    private final Object timerLock = new Object();

    @Inject
    public ScheduleServiceBean(ScheduleDao schedules, JobQueueDao jobs, WorkerService worker,
            OrchestratorService orchestrator, ScheduleTimers timers) {
        this.schedules = schedules;
        this.jobs = jobs;
        this.worker = worker;
        this.orchestrator = orchestrator;
        this.timers = timers;
    }

    @Override
    public Schedule create(String username, Settings settings) {
        long id = schedules.save(checked(null, username, settings));
        setTimer(id);
        return schedules.find(id).orElseThrow(() -> notFound(id));
    }

    @Override
    public Schedule get(String username, boolean admin, long id) {
        return schedules.find(id).filter(schedule -> admin || username.equals(schedule.createdBy()))
                .orElseThrow(() -> notFound(id));
    }

    @Override
    public List<Schedule> list(String username, boolean admin) {
        return schedules.list(admin ? null : username);
    }

    @Override
    public Schedule update(String username, boolean admin, long id, Settings settings) {
        Schedule old = get(username, admin, id);
        schedules.update(checked(id, old.createdBy(), settings));
        setTimer(id);
        return get(username, admin, id);
    }

    @Override
    public Schedule setEnabled(String username, boolean admin, long id, boolean enabled) {
        Schedule old = get(username, admin, id);
        return update(username, admin, id, new Settings(old.name(), old.cron(), old.jobType(), old.payload(), enabled));
    }

    @Override
    public void delete(String username, boolean admin, long id) {
        get(username, admin, id);
        schedules.delete(id);
        setTimer(id);
    }

    @Override
    public void run(long id) {
        try {
            Schedule schedule = schedules.find(id).filter(Schedule::enabled).orElse(null);
            if (schedule == null) { // deleted together with its user, or paused at this moment
                setTimer(id);
                return;
            }
            Instant now = Instant.now();
            Instant next = next(schedule.cron(), now);
            if (isRunning(schedule.lastJobId())) {
                LOG.info("Schedule " + id + " skipped: its last job " + schedule.lastJobId() + " has not ended yet");
                schedules.setNextFireAt(id, next);
                return;
            }
            start(schedule, now, next);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Schedule " + id + " could not start its job", e);
        }
    }

    private void start(Schedule schedule, Instant now, Instant next) {
        long id = schedule.id();
        JobId job;
        try {
            job = orchestrator.scheduleJob(schedule.jobType(), schedule.payload(), "schedule-" + id,
                    schedule.createdBy());
        } catch (StackflowException e) { // for example, its job type was switched off since
            LOG.warning("Schedule " + id + " skipped: " + e.getMessage());
            schedules.setNextFireAt(id, next);
            return;
        }
        schedules.fired(id, job, now, next);
    }

    @Override
    public void startTimers() {
        try {
            for (Schedule schedule : schedules.findEnabled()) {
                startTimer(schedule);
            }
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "The schedules could not be read", e);
        }
    }

    /** A problem with one schedule does not stop the others, nor the start of the server. */
    private void startTimer(Schedule schedule) {
        try {
            schedules.setNextFireAt(schedule.id(), next(schedule.cron(), Instant.now()));
            setTimer(schedule.id());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Schedule " + schedule.id() + " could not be set", e);
        }
    }

    /** Sets or removes the timer, as the table says now. */
    private void setTimer(long id) {
        synchronized (timerLock) {
            schedules.find(id).filter(Schedule::enabled).ifPresentOrElse(
                    schedule -> timers.set(id, schedule.cron(), () -> run(id)), () -> timers.remove(id));
        }
    }

    private Schedule checked(Long id, String owner, Settings settings) {
        Instant now = Instant.now();
        Instant next = next(settings.cron(), now);
        worker.validate(settings.jobType(), settings.payload());
        return new Schedule(id, settings.name(), settings.cron(), settings.jobType(), settings.payload(),
                settings.enabled(), owner, null, null, settings.enabled() ? next : null, now);
    }

    private boolean isRunning(JobId job) {
        return job != null && jobs.find(job).filter(last -> !last.status().isFinal()).isPresent();
    }

    private static Instant next(String cron, Instant after) {
        return CronTimes.parse(cron, ZoneId.systemDefault()).next(after).orElse(null);
    }

    private static NotFoundException notFound(long id) {
        return new NotFoundException("Schedule not found: " + id);
    }
}
