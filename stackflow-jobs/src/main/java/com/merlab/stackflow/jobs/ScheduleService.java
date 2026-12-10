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

import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.job.Schedule;
import java.util.List;
import java.util.Map;

/**
 * Schedules (D6.3, DISENO_REVISION_3 §7): jobs that start at certain times, in the time zone of the server.
 *
 * <p>Everybody sees only their own schedules, an ADMIN all of them; the one of somebody else is a 404, like one that does
 * not exist. The methods that store something throw {@code ValidationFailedException} (400) for a wrong cron expression or
 * payload and {@code CapabilityNotSupportedException} (409) if nothing here runs the job type.</p>
 */
public interface ScheduleService {

    /**
     * What a user decides about a schedule.
     *
     * @param payload input of the jobs; {@code null} for none
     * @param enabled {@code false}: paused
     */
    record Settings(String name, String cron, JobType jobType, Map<String, Object> payload, boolean enabled) {

        public Settings {
            payload = payload == null ? Map.of() : payload;
        }
    }

    /** @param username its owner, who also owns the jobs it starts */
    Schedule create(String username, Settings settings);

    Schedule get(String username, boolean admin, long id);

    /** By name. */
    List<Schedule> list(String username, boolean admin);

    Schedule update(String username, boolean admin, long id, Settings settings);

    /** Pauses or resumes it. A job that is already running goes on. */
    Schedule setEnabled(String username, boolean admin, long id, boolean enabled);

    /** The jobs it has started stay. */
    void delete(String username, boolean admin, long id);

    /** The timer calls it: starts the job, unless the last one has not ended yet. Never throws. */
    void run(long id);

    /** At start: sets the timers again. What was due while the server was off is not made up for. */
    void startTimers();
}
