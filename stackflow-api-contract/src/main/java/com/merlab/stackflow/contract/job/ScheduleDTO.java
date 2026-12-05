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
package com.merlab.stackflow.contract.job;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * A cron schedule that starts a job of {@code jobType} with {@code payload} each time it fires
 * ({@code /schedules}, table {@code schedules}; {@code ScheduleServiceBean} on the EJB {@code TimerService}).
 *
 * <p>Used in requests and responses. In {@code POST /schedules} and {@code PUT /schedules/{id}} the server
 * ignores {@code id}, {@code lastFireAt} and {@code nextFireAt}. {@code POST /schedules/{id}/pause} and
 * {@code /resume} switch {@code enabled}.</p>
 *
 * <p>{@code cron} has the five Unix fields {@code minute hour day-of-month month day-of-week}, e.g.
 * {@code 0 6 * * 1-5} (06:00 on weekdays). The contract checks only the shape (five fields with cron
 * characters); the server checks the values and answers 400 if they are wrong. Times are in the server
 * time zone.</p>
 *
 * <p>Example: {@code {"id":2,"name":"nightly retrain","cron":"30 2 * * *","jobType":"MODELFORGE_TRAIN",
 * "payload":{"modelId":5},"enabled":true,"nextFireAt":"2026-12-06T02:30:00Z"}}</p>
 *
 * @param id         schedule id; {@code null} in a request
 * @param name       label, at most 150 characters
 * @param cron       five-field cron expression, at most 100 characters
 * @param jobType    type of the job to start, see {@link JobTypes}
 * @param payload    payload of each job; optional
 * @param enabled    whether it fires; {@code null} in a request means {@code true}
 * @param lastFireAt last time it started a job, ISO-8601 text; only in responses
 * @param nextFireAt next time it will fire, ISO-8601 text; only in responses, {@code null} when paused
 */
public record ScheduleDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 100) @Pattern(regexp = CRON_PATTERN) String cron,
        @NotBlank @Pattern(regexp = JobTypes.PATTERN) String jobType,
        Map<String, Object> payload,
        Boolean enabled,
        String lastFireAt,
        String nextFireAt) {

    /** Shape of a five-field cron expression: fields of digits, letters and {@code * / , - ?}, one space apart. */
    public static final String CRON_PATTERN = "[0-9A-Za-z*/,?-]+( [0-9A-Za-z*/,?-]+){4}";

    /** A request body with only the fields a client sets. */
    public static ScheduleDTO request(String name, String cron, String jobType, Map<String, Object> payload) {
        return new ScheduleDTO(null, name, cron, jobType, payload, null, null, null);
    }

    /** Whether the schedule fires; {@code true} when {@code enabled} is not given. */
    public boolean active() {
        return enabled == null || enabled;
    }
}
