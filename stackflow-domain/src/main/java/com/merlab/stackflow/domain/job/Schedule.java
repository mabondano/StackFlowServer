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
package com.merlab.stackflow.domain.job;

import java.time.Instant;
import java.util.Map;

/**
 * A schedule (D6.2): starts a job of {@code jobType} each time {@code cron} fires. Immutable.
 *
 * @param id         given by the database; {@code null} before it is stored
 * @param name       label
 * @param cron       five Unix fields: minute, hour, day of month, month, day of week
 * @param jobType    type of the jobs it starts
 * @param payload    their input; never {@code null}
 * @param enabled    {@code false} while it is paused
 * @param createdBy  its user, who also owns the jobs; a schedule is deleted together with its user
 * @param lastJobId  the last job it started; {@code null} before the first one
 * @param lastFireAt when it started that job
 * @param nextFireAt when it fires next; {@code null} while it is paused
 * @param createdAt  when it was created
 */
public record Schedule(Long id, String name, String cron, JobType jobType, Map<String, Object> payload, boolean enabled,
        String createdBy, JobId lastJobId, Instant lastFireAt, Instant nextFireAt, Instant createdAt) {

    public Schedule {
        payload = payload == null ? Map.of() : payload;
    }
}
