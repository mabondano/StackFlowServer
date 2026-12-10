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

import com.merlab.stackflow.jobs.ScheduleTimers;
import io.quarkus.scheduler.Scheduled.ConcurrentExecution;
import io.quarkus.scheduler.Scheduler;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/** {@link ScheduleTimers} with {@code quarkus-scheduler} (D6.3). */
@ApplicationScoped
public class QuarkusScheduleTimers implements ScheduleTimers {

    private final Scheduler scheduler;

    @Inject
    public QuarkusScheduleTimers(Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    @Override
    public void set(long id, String cron, Runnable task) {
        remove(id);
        scheduler.newJob(identity(id))
                .setCron(cron)
                .setConcurrentExecution(ConcurrentExecution.SKIP)
                .setTask(execution -> task.run())
                .schedule();
    }

    @Override
    public void remove(long id) {
        scheduler.unscheduleJob(identity(id));
    }

    static String identity(long id) {
        return "schedule-" + id;
    }
}
