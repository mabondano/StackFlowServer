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

/** The timers behind the schedules (D6.3). The host implements them, so this module does not depend on Quarkus. */
public interface ScheduleTimers {

    /**
     * Sets the timer of a schedule, in place of its former one.
     *
     * @param id   of the schedule
     * @param cron five Unix fields, already checked
     * @param task to run each time, in a thread of its own, never twice at once
     */
    void set(long id, String cron, Runnable task);

    /** Removes the timer, if there is one. */
    void remove(long id);
}
