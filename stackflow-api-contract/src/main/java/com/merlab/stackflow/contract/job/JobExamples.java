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
 * Real JSON examples of {@code /jobs} (D4.2), for the OpenAPI documentation ({@code @ExampleObject}) and for clients.
 * {@code JobExamplesTest} reads each one into its DTO and validates it.
 */
public final class JobExamples {

    /** {@code POST /jobs}: finished at once. */
    public static final String CREATE_ECHO = """
            {"type":"TEST_ECHO","payload":{"text":"Hello StackFlow"}}""";

    /** {@code POST /jobs}: works for half a minute, so there is time to follow or cancel it. */
    public static final String CREATE_SLOW = """
            {"type":"TEST_ECHO","payload":{"text":"Hello StackFlow","seconds":30}}""";

    /** 202: accepted, not started yet. */
    public static final String CREATED = """
            {"jobId":"3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34","type":"TEST_ECHO","status":"PENDING",
             "createdAt":"2026-12-10T18:30:00Z","correlationId":"7c1d9e52-84b0-4f36-a5c7-2e90d6b1f483"}""";

    /** {@code GET /jobs/{jobId}}: a worker is busy with it. */
    public static final String RUNNING = """
            {"jobId":"3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34","type":"TEST_ECHO","status":"RUNNING",
             "createdAt":"2026-12-10T18:30:00Z","startedAt":"2026-12-10T18:30:00Z",
             "correlationId":"7c1d9e52-84b0-4f36-a5c7-2e90d6b1f483"}""";

    /** {@code DELETE /jobs/{jobId}}: the running job has been told to stop. */
    public static final String CANCELLING = """
            {"jobId":"3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34","type":"TEST_ECHO","status":"CANCELLING",
             "createdAt":"2026-12-10T18:30:00Z","startedAt":"2026-12-10T18:30:00Z",
             "correlationId":"7c1d9e52-84b0-4f36-a5c7-2e90d6b1f483"}""";

    /** {@code GET /jobs}: the newest job first. */
    public static final String PAGE = """
            {"items":[
              {"jobId":"3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34","type":"TEST_ECHO","status":"RUNNING",
               "createdAt":"2026-12-10T18:30:00Z","startedAt":"2026-12-10T18:30:00Z",
               "correlationId":"7c1d9e52-84b0-4f36-a5c7-2e90d6b1f483"},
              {"jobId":"a91c4e07-2f68-4d3b-b15a-60e8c7d9f214","type":"TEST_ECHO","status":"COMPLETED",
               "createdAt":"2026-12-10T18:21:07Z","startedAt":"2026-12-10T18:21:07Z",
               "finishedAt":"2026-12-10T18:21:07Z","correlationId":"e0b46d18-3a95-4c72-9f61-d857a2c03be9"}],
             "total":2,"offset":0,"limit":50}""";

    /** {@code GET /jobs/{jobId}/events}: the next call sends {@code after=3}. */
    public static final String EVENTS = """
            {"jobId":"3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34","status":"RUNNING","nextSequence":3,"events":[
              {"sequence":1,"timestamp":"2026-12-10T18:30:00Z","node":"echo","status":"STARTED"},
              {"sequence":2,"timestamp":"2026-12-10T18:30:01Z","node":"echo","status":"RUNNING",
               "message":"1 of 30 seconds"},
              {"sequence":3,"timestamp":"2026-12-10T18:30:02Z","node":"echo","status":"RUNNING",
               "message":"2 of 30 seconds"}]}""";

    /** {@code GET /jobs/{jobId}/result}: it worked. */
    public static final String RESULT = """
            {"jobId":"3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34","type":"TEST_ECHO","status":"COMPLETED",
             "result":{"echo":"Hello StackFlow"},"completedAt":"2026-12-10T18:30:30Z"}""";

    /** {@code GET /jobs/{jobId}/result}: it failed; the answer is still 200, the error is the result. */
    public static final String RESULT_FAILED = """
            {"jobId":"3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34","type":"TEST_ECHO","status":"FAILED",
             "error":{"code":"SERVER_RESTART","status":500,
               "message":"The server was restarted while the job was running",
               "correlationId":"7c1d9e52-84b0-4f36-a5c7-2e90d6b1f483","details":[]},
             "completedAt":"2026-12-10T18:31:12Z"}""";

    /** 400: the payload does not fit the type. */
    public static final String ERROR_PAYLOAD = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"5b9e03d7-61fa-4c8b-92d4-e7a1f0c35d26",
             "details":[{"field":"payload.seconds","message":"must be a whole number from 0 to 60"}]}""";

    /** 400: a filter of the list is wrong. */
    public static final String ERROR_FILTER = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"5b9e03d7-61fa-4c8b-92d4-e7a1f0c35d26",
             "details":[{"field":"status",
               "message":"must be one of PENDING, RUNNING, CANCELLING, COMPLETED, FAILED, CANCELLED"}]}""";

    /** 404. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Job not found: 00000000-0000-4000-8000-000000000000",
             "correlationId":"5b9e03d7-61fa-4c8b-92d4-e7a1f0c35d26","details":[]}""";

    /** 409: nothing on this server can do this kind of work. */
    public static final String ERROR_TYPE = """
            {"code":"CAPABILITY_NOT_SUPPORTED","status":409,"message":"This server cannot run jobs of type MODELFORGE_TRAIN",
             "correlationId":"5b9e03d7-61fa-4c8b-92d4-e7a1f0c35d26","details":[]}""";

    /** 409: no result yet. */
    public static final String ERROR_NOT_FINISHED = """
            {"code":"JOB_NOT_FINISHED","status":409,
             "message":"Job 3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34 is RUNNING and has no result yet",
             "correlationId":"5b9e03d7-61fa-4c8b-92d4-e7a1f0c35d26","details":[]}""";

    /** 409: too late to cancel. */
    public static final String ERROR_FINISHED = """
            {"code":"CONFLICT","status":409,
             "message":"Job 3f2b8c1e-5d47-4a90-8e6b-1c9d7f0a2b34 is COMPLETED and cannot be cancelled",
             "correlationId":"5b9e03d7-61fa-4c8b-92d4-e7a1f0c35d26","details":[]}""";

    /** {@code POST /jobs/{jobId}/post-process-tasks}: if the job works, start this one. */
    public static final String FOLLOW_UP = """
            {"jobType":"TEST_ECHO","payload":{"text":"The first job has worked"},"onStatus":"COMPLETED"}""";

    /** {@code POST /jobs/{jobId}/post-process-tasks}: if the job is cancelled, start this one. */
    public static final String FOLLOW_UP_CANCELLED = """
            {"jobType":"TEST_ECHO","payload":{"text":"The first job was cancelled"},"onStatus":"CANCELLED"}""";

    /** 201: the job is still running. */
    public static final String FOLLOW_UP_WAITING = """
            {"id":5,"jobType":"TEST_ECHO","payload":{"text":"The first job has worked"},"onStatus":"COMPLETED",
             "status":"WAITING","createdAt":"2026-12-10T18:30:05Z"}""";

    /** {@code GET /jobs/{jobId}/post-process-tasks}, after the job has worked. */
    public static final String FOLLOW_UPS = """
            [{"id":5,"jobType":"TEST_ECHO","payload":{"text":"The first job has worked"},"onStatus":"COMPLETED",
              "status":"STARTED","startedJobId":"c81f5a36-0e9d-4b72-8a4c-97d2e6b0f15a",
              "createdAt":"2026-12-10T18:30:05Z"},
             {"id":6,"jobType":"TEST_ECHO","payload":{"text":"The first job was cancelled"},"onStatus":"CANCELLED",
              "status":"SKIPPED","createdAt":"2026-12-10T18:30:09Z"}]""";

    private JobExamples() {
    }
}
