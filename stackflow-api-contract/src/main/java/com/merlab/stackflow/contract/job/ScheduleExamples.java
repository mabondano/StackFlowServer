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

/**
 * Real JSON examples of {@code /schedules} (D6.4), for the OpenAPI documentation ({@code @ExampleObject}) and for clients.
 * {@code ScheduleExamplesTest} reads each one into its DTO and validates it.
 */
public final class ScheduleExamples {

    /** {@code POST /schedules}: every day at 08:00. */
    public static final String CREATE_DAILY = """
            {"name":"Good morning","cron":"0 8 * * *","jobType":"TEST_ECHO","payload":{"text":"Good morning"}}""";

    /** {@code POST /schedules}: the first job starts within a minute, to see it work. */
    public static final String CREATE_EVERY_MINUTE = """
            {"name":"Every minute","cron":"* * * * *","jobType":"TEST_ECHO","payload":{"text":"One more minute"}}""";

    /** {@code POST /schedules}: two scenarios every night, with the program that is then in use (GSM7.3). */
    public static final String CREATE_SCENARIOS = """
            {"name":"Voices every night","cron":"0 2 * * *","jobType":"ML_SCENARIO",
             "payload":{"scenarioIds":[5,6],"revision":"LATEST"}}""";

    /** {@code POST /schedules}: every Monday, all my scenarios with a reference run (GSM7.3). */
    public static final String CREATE_REGRESSION = """
            {"name":"Weekly regression","cron":"0 3 * * 1","jobType":"SCENARIO_REGRESSION",
             "payload":{"revision":"LATEST","tolerance":0.001}}""";

    /** {@code PUT /schedules/{id}}: now only on weekdays, and earlier. */
    public static final String UPDATE = """
            {"name":"Good morning, weekdays","cron":"30 6 * * 1-5","jobType":"TEST_ECHO",
             "payload":{"text":"Good morning"},"enabled":true}""";

    /** 201, and {@code POST /schedules/{id}/resume}: it has not started a job yet. */
    public static final String SCHEDULE = """
            {"id":2,"name":"Good morning","cron":"0 8 * * *","jobType":"TEST_ECHO","payload":{"text":"Good morning"},
             "enabled":true,"nextFireAt":"2026-12-12T07:00:00Z"}""";

    /** The answer to {@link #UPDATE}. */
    public static final String UPDATED = """
            {"id":2,"name":"Good morning, weekdays","cron":"30 6 * * 1-5","jobType":"TEST_ECHO",
             "payload":{"text":"Good morning"},"enabled":true,"lastFireAt":"2026-12-12T07:00:00Z",
             "nextFireAt":"2026-12-14T05:30:00Z"}""";

    /** {@code POST /schedules/{id}/pause}: no next time. */
    public static final String PAUSED = """
            {"id":2,"name":"Good morning","cron":"0 8 * * *","jobType":"TEST_ECHO","payload":{"text":"Good morning"},
             "enabled":false,"lastFireAt":"2026-12-12T07:00:00Z"}""";

    /** {@code GET /schedules}: by name. */
    public static final String LIST = """
            [{"id":3,"name":"Every minute","cron":"* * * * *","jobType":"TEST_ECHO",
              "payload":{"text":"One more minute"},"enabled":false,"lastFireAt":"2026-12-11T17:42:00Z"},
             {"id":2,"name":"Good morning","cron":"0 8 * * *","jobType":"TEST_ECHO","payload":{"text":"Good morning"},
              "enabled":true,"nextFireAt":"2026-12-12T07:00:00Z"}]""";

    /** 400: there is no hour 24. */
    public static final String ERROR_CRON = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"5b9e03d7-61fa-4c8b-92d4-e7a1f0c35d26",
             "details":[{"field":"cron",
               "message":"Failed to parse cron expression. Value 24 not in range [0, 23]"}]}""";

    /** 404. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Schedule not found: 999",
             "correlationId":"5b9e03d7-61fa-4c8b-92d4-e7a1f0c35d26","details":[]}""";

    private ScheduleExamples() {
    }
}
