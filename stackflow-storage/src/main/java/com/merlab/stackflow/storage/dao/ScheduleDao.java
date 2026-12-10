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
package com.merlab.stackflow.storage.dao;

import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.Schedule;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Schedules, table {@code schedules} (D6.2). */
public interface ScheduleDao {

    /**
     * Stores a new schedule; its {@code id} is ignored.
     *
     * @return the id
     * @throws com.merlab.stackflow.domain.error.NotFoundException if its user does not exist
     */
    long save(Schedule schedule);

    Optional<Schedule> find(long id);

    /** @param username only those of this user; {@code null} for all. By name. */
    List<Schedule> list(String username);

    /** Those that are not paused; the server sets their timers at start. */
    List<Schedule> findEnabled();

    /**
     * Changes what a user can change: name, cron, job type, payload, enabled and the next time that follows from them.
     *
     * @return {@code false} if it does not exist
     */
    boolean update(Schedule schedule);

    /**
     * Notes that it has started a job. Touches nothing else, so a change made at the same moment is not lost.
     *
     * @return {@code false} if it does not exist any more
     */
    boolean fired(long id, JobId job, Instant firedAt, Instant nextFireAt);

    /** Only the next time: it did not start a job this time, or the server was off. */
    void setNextFireAt(long id, Instant nextFireAt);

    /** The jobs it has started stay. @return {@code false} if it does not exist */
    boolean delete(long id);
}
