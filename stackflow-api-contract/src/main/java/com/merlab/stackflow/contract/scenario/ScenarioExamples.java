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
package com.merlab.stackflow.contract.scenario;

/** Real JSON examples of {@code /scenarios} (GSM5.4), for the OpenAPI documentation and for clients. */
public final class ScenarioExamples {

    /** {@code POST}: prepared before there is a program; it needs no ids, so it works as it is. */
    public static final String CREATE_DRAFT = """
            {"name":"Short voice","description":"Eight values at 8 kHz, for PUT /projects/{id}/pipeline with a low-pass",
             "config":{"cutoff":0.2},
             "stackSnapshot":[{"type":"SIGNAL","value":[0.0,0.7,1.0,0.7,0.0,-0.7,-1.0,-0.7],
                               "meta":{"sampleRate":8000}}]}""";

    /** {@code POST}: the program of project 4 with a stored signal. */
    public static final String CREATE = """
            {"name":"Noisy voice","description":"Test recording, 44.1 kHz","projectId":4,
             "data":[{"ref":"signal:12","role":"input"}],"config":{"cutoff":0.2}}""";

    /** {@code PUT}: the draft gets its project. */
    public static final String UPDATE = """
            {"name":"Short voice","description":"Eight values at 8 kHz","projectId":4,"config":{"cutoff":0.3},
             "stackSnapshot":[{"type":"SIGNAL","value":[0.0,0.7,1.0,0.7,0.0,-0.7,-1.0,-0.7],
                               "meta":{"sampleRate":8000}}]}""";

    /** One scenario that can run. */
    public static final String SCENARIO = """
            {"id":5,"name":"Noisy voice","description":"Test recording, 44.1 kHz","projectId":4,"pipelineVersion":3,
             "data":[{"id":21,"ref":"signal:12","role":"input","available":true}],"config":{"cutoff":0.2},
             "status":"READY","missing":[],"golden":false,"createdBy":1,
             "createdAt":"2026-12-15T12:00:00Z","updatedAt":"2026-12-15T12:00:00Z"}""";

    /** {@code GET /scenarios}: the second one has no project yet, and its dataset was deleted. */
    public static final String PAGE = """
            {"items":[{"id":5,"name":"Noisy voice","projectId":4,"pipelineVersion":3,
                       "data":[{"id":21,"ref":"signal:12","role":"input","available":true}],"config":{"cutoff":0.2},
                       "status":"READY","missing":[],"golden":false,"createdBy":1,
                       "createdAt":"2026-12-15T12:00:00Z","updatedAt":"2026-12-15T12:00:00Z"},
                      {"id":6,"name":"Quiet EURUSD",
                       "data":[{"id":22,"ref":"dataset:3","role":"candles","available":false}],"config":{"window":20},
                       "status":"DRAFT","missing":["projectId","dataset:3"],"golden":false,"createdBy":1,
                       "createdAt":"2026-12-15T12:10:00Z","updatedAt":"2026-12-15T12:10:00Z"}],
             "total":2,"offset":0,"limit":50}""";

    /** {@code POST /scenarios/{id}/entities}. */
    public static final String ADD_DATA = """
            {"ref":"signal:12","role":"input"}""";

    /** Answer of {@code POST /scenarios/{id}/entities}. */
    public static final String DATA = """
            {"id":21,"ref":"signal:12","role":"input","available":true}""";

    /** {@code GET /scenarios/{id}/entities}. */
    public static final String DATA_LIST = """
            [{"id":21,"ref":"signal:12","role":"input","available":true},
             {"id":23,"ref":"dataset:3","available":false}]""";

    /** {@code POST /scenarios/{id}/runs}: the version that the scenario keeps. */
    public static final String RUN_FIXED = """
            {"revision":"FIXED"}""";

    /** {@code POST /scenarios/{id}/runs}: the version in use in the project. */
    public static final String RUN_LATEST = """
            {"revision":"LATEST"}""";

    /** The job that runs scenarios. */
    public static final String RUN_JOB = """
            {"jobId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","type":"ML_SCENARIO","status":"PENDING",
             "createdAt":"2026-12-15T12:00:00Z"}""";

    /** {@code POST /scenarios/runs}. */
    public static final String RUN_MANY = """
            {"scenarioIds":[5,6,99],"revision":"FIXED"}""";

    /** Answer of {@code POST /scenarios/runs}. */
    public static final String RUN_MANY_ANSWER = """
            {"job":{"jobId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","type":"ML_SCENARIO","status":"PENDING",
                    "createdAt":"2026-12-15T12:00:00Z"},
             "accepted":[5],
             "skipped":[{"scenarioId":6,"reason":"NOT_READY","missing":["projectId"]},
                        {"scenarioId":99,"reason":"NOT_FOUND","missing":[]}]}""";

    /** {@code GET /scenarios/{id}/runs}: the newest first; it failed. */
    public static final String RUNS = """
            {"items":[{"id":18,"scenarioId":5,"jobId":"7a1e4c90-52bd-4e8f-a3c6-0d9b7f2e1845","status":"FAILED","userId":1,
                       "projectId":4,"pipelineVersion":4,"revision":"LATEST",
                       "steps":[{"kind":"RPN","operation":"window movavg"}],"config":{"window":0},"data":[],"metrics":{},
                       "error":{"code":"UNPROCESSABLE_RESULT","status":422,
                                "message":"steps[0] window movavg: the window must be at least 1","details":[]},
                       "startedAt":"2026-12-15T12:10:00Z","finishedAt":"2026-12-15T12:10:00Z"},
                      {"id":17,"scenarioId":5,"jobId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","status":"COMPLETED",
                       "userId":1,"projectId":4,"pipelineVersion":3,"revision":"FIXED",
                       "steps":[{"kind":"RPN","operation":"norm"},{"kind":"RPN","operation":"cutoff lpf"}],
                       "config":{"cutoff":0.2},
                       "data":[{"ref":"signal:12",
                                "sha256":"9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"}],
                       "outputs":[{"type":"SIGNAL","value":[0.5,0.6,0.58,0.464]}],"metrics":{},
                       "startedAt":"2026-12-15T12:00:00Z","finishedAt":"2026-12-15T12:00:01Z"}],
             "total":2,"offset":0,"limit":50}""";

    /** {@code GET /scenarios/{id}/runs/{a}/compare/{b}}: the configuration was not the same. */
    public static final String COMPARE = """
            {"runA":17,"runB":23,"equal":false,"differenceCount":2,
             "differences":[{"path":"outputs[0].value[0]","a":0.5,"b":0.55,"delta":0.05},
                            {"path":"outputs[0].value[1]","a":0.6,"b":0.61,"delta":0.01}],
             "changed":["config"],"tolerance":0.001}""";

    /** {@code PUT /scenarios/{id}/golden}. */
    public static final String GOLDEN = """
            {"runId":17}""";

    /** The scenario with its reference. */
    public static final String GOLDEN_SCENARIO = """
            {"id":5,"name":"Noisy voice","projectId":4,"pipelineVersion":3,
             "data":[{"id":21,"ref":"signal:12","role":"input","available":true}],"config":{"cutoff":0.2},
             "status":"READY","missing":[],"golden":true,"goldenRunId":17,"createdBy":1,
             "createdAt":"2026-12-15T12:00:00Z","updatedAt":"2026-12-15T12:30:00Z"}""";

    /** {@code POST /scenarios/golden/runs}: does the program in use still give the same? */
    public static final String REGRESSION = """
            {"revision":"LATEST","tolerance":0.001}""";

    /** Answer of {@code POST /scenarios/golden/runs}. */
    public static final String REGRESSION_ANSWER = """
            {"job":{"jobId":"b8f3d2a6-417e-4c95-a0d8-63e9c1f7b524","type":"SCENARIO_REGRESSION","status":"PENDING",
                    "createdAt":"2026-12-15T12:40:00Z"},
             "accepted":[5],"skipped":[]}""";

    /** 400: the run belongs to another scenario, or there is none. */
    public static final String ERROR_WRONG_RUN = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"6e2b90c4-d8f1-4a37-b5e6-c70a3f9d1842",
             "details":[{"field":"runId","message":"scenario 5 has no run 99"}]}""";

    /** 409: only a completed run can be compared or be the reference. */
    public static final String ERROR_NO_RESULT = """
            {"code":"CONFLICT","status":409,"message":"Run 18 has no result: it is FAILED",
             "correlationId":"f04a7d1e-3b62-4985-9ce7-28d5b6a0e3f9","details":[]}""";

    /** 404: the run. */
    public static final String ERROR_NO_RUN = """
            {"code":"NOT_FOUND","status":404,"message":"Scenario 5 has no run 99",
             "correlationId":"a9c5e7f2-0d48-4b1a-8637-e1f4d2b09c5a","details":[]}""";

    /** 409: nothing to compare with. */
    public static final String ERROR_NO_GOLDEN = """
            {"code":"CONFLICT","status":409,"message":"No scenario has a reference run",
             "correlationId":"37d1b8e5-a6f0-4c29-91d4-5b0e8c7f2a63","details":[]}""";

    /** 409: the scenario is a draft. */
    public static final String ERROR_NOT_READY = """
            {"code":"CONFLICT","status":409,"message":"Scenario 6 is not ready; missing: projectId",
             "correlationId":"82c5f0d7-e149-4b36-a8f2-6d3b9e7c1a50",
             "details":[{"field":"projectId","message":"the scenario has no project"}]}""";

    /** 409: none of many scenarios can run. */
    public static final String ERROR_NONE_READY = """
            {"code":"CONFLICT","status":409,"message":"None of the scenarios can run",
             "correlationId":"1b94e6a3-70cf-4d58-92b1-f5e8a0d7c362",
             "details":[{"field":"scenario:6","message":"NOT_READY: projectId"},
                        {"field":"scenario:99","message":"NOT_FOUND"}]}""";

    /** 403: the creator has left the project. */
    public static final String ERROR_NOT_MEMBER = """
            {"code":"FORBIDDEN","status":403,"message":"Only a member of its project or an ADMIN may run scenario 5",
             "correlationId":"d5a7c3f8-164e-4b09-8d2a-9e0f7b6c5143","details":[]}""";

    /** 400: the signal does not exist, or nobody lends it. */
    public static final String ERROR_DATA = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"c81f5d2e-4b97-4a06-8e3d-72a9f0b6c154",
             "details":[{"field":"data[0].ref","message":"there is no signal:12 that the scenario can use"}]}""";

    /** 400 of {@code POST /scenarios/{id}/entities}. */
    public static final String ERROR_REF = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"35e0a9b7-d16c-4f82-9b40-e8c7d2f5a163",
             "details":[{"field":"ref","message":"there is no signal:12 that the scenario can use"}]}""";

    /** 403: somebody else created it. */
    public static final String ERROR_NOT_CREATOR = """
            {"code":"FORBIDDEN","status":403,"message":"Only its creator or an ADMIN may change scenario 5",
             "correlationId":"f27b4c90-8a5e-4d13-b6f9-01d3e7a8c245","details":[]}""";

    /** 403: only a member of the project. */
    public static final String ERROR_DELETE = """
            {"code":"FORBIDDEN","status":403,
             "message":"Only its creator, the owner of the project or an ADMIN may delete scenario 5",
             "correlationId":"9d60e3f1-27ab-4c58-a4d7-5b8f1c0e6a92","details":[]}""";

    /** 404: no such scenario, or the user may not see it. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Scenario not found: 42",
             "correlationId":"4ea8d7c2-f035-4b91-86de-3c1a9b5f7028","details":[]}""";

    /** 404: the data is not in the scenario. */
    public static final String ERROR_NO_DATA = """
            {"code":"NOT_FOUND","status":404,"message":"Scenario 5 has no data 99",
             "correlationId":"b05c8e1f-6d72-4a39-95c3-d7f4a2e0b816","details":[]}""";

    private ScenarioExamples() {
    }
}
