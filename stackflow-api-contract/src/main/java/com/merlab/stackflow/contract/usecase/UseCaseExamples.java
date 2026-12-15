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
package com.merlab.stackflow.contract.usecase;

/** Real JSON examples of {@code /usecases} (GSM8.3, steps GSM10.3, runs GSM11.4), for OpenAPI and for clients. */
public final class UseCaseExamples {

    /** {@code POST}: only an idea; it works without projects and scenarios. */
    public static final String CREATE_IDEA = """
            {"name":"Noise in old recordings","description":"Find the cutoff that keeps the voice and removes the hiss",
             "operations":[{"name":"Listen to both","params":{"seconds":10}}]}""";

    /** {@code POST}: ready to run; it works without projects and scenarios. */
    public static final String CREATE_STEPS = """
            {"name":"How much does normalizing change","description":"A sine wave, normalized, and what changed",
             "config":{"window":3},
             "steps":[{"name":"wave","kind":"RPN","operation":"8 1 1 0 0 gsinall"},
                      {"name":"smooth","kind":"RPN","input":["wave"],"operation":"window movavg"},
                      {"name":"normalized","kind":"RPN","input":["smooth"],"operation":"norm"},
                      {"name":"changed","kind":"COMPARE","input":["smooth","normalized"],"params":{"tolerance":0.001}}],
             "output":"normalized"}""";

    /** {@code POST}: two averages of a price, what lies between them, and whether they are the same. */
    public static final String CREATE_TRADING = """
            {"name":"Two averages of EURUSD","description":"Only calculates; it sends no orders",
             "steps":[{"name":"fast","kind":"SCENARIO","id":6},
                      {"name":"slow","kind":"SCENARIO","id":7},
                      {"name":"difference","kind":"RPN","input":["fast","slow"],"operation":"-"},
                      {"name":"same","kind":"COMPARE","input":["fast","slow"],"params":{"tolerance":0.001}}],
             "output":"difference"}""";

    /** {@code POST}: clean a voice, calculate its spectrum and store it. */
    public static final String CREATE_AUDIO = """
            {"name":"Clean and analyze a voice",
             "steps":[{"name":"clean","kind":"SCENARIO","id":5},
                      {"name":"spectrum","kind":"PROJECT","id":4,"input":["clean"]},
                      {"name":"stored","kind":"SAVE","input":["clean"],"operation":"signal:Clean voice"}],
             "output":"spectrum"}""";

    /** {@code POST}: two markets with the same program. */
    public static final String CREATE = """
            {"name":"EURUSD analysis","description":"Compares two markets with the same program",
             "references":[{"type":"PROJECT","id":4,"role":"indicators"},
                           {"type":"SCENARIO","id":6,"role":"calm market"}],
             "operations":[{"name":"Compare results","params":{"tolerance":0.001}}]}""";

    /** {@code PUT}: one more scenario. */
    public static final String UPDATE = """
            {"name":"EURUSD analysis","description":"Compares three markets with the same program",
             "references":[{"type":"PROJECT","id":4,"role":"indicators"},
                           {"type":"SCENARIO","id":6,"role":"calm market"},
                           {"type":"SCENARIO","id":7,"role":"market after news"}],
             "operations":[{"name":"Compare results","params":{"tolerance":0.01}}]}""";

    /** One use case, as in the answer of {@code POST}, {@code PUT} and {@code GET /usecases/{id}}. */
    public static final String USE_CASE = """
            {"id":2,"name":"EURUSD analysis","description":"Compares two markets with the same program",
             "references":[{"type":"PROJECT","id":4,"role":"indicators","available":true},
                           {"type":"SCENARIO","id":6,"role":"calm market","available":true}],
             "operations":[{"name":"Compare results","params":{"tolerance":0.001}}],
             "config":{},"steps":[{"name":"calm","kind":"SCENARIO","id":6}],"output":"calm","status":"READY","missing":[],
             "createdBy":1,"createdAt":"2026-12-15T12:00:00Z","updatedAt":"2026-12-15T12:00:00Z"}""";

    /** {@code GET /usecases}: the scenario of the second one was deleted. */
    public static final String LIST = """
            [{"id":2,"name":"EURUSD analysis","description":"Compares two markets with the same program",
              "references":[{"type":"PROJECT","id":4,"role":"indicators","available":true}],
              "operations":[{"name":"Compare results","params":{"tolerance":0.001}}],"config":{},
              "steps":[{"name":"calm","kind":"SCENARIO","id":6}],"status":"READY","missing":[],
              "createdBy":1,"createdAt":"2026-12-15T12:00:00Z","updatedAt":"2026-12-15T12:00:00Z"},
             {"id":3,"name":"Voice quality","references":[{"type":"SCENARIO","id":5,"available":false}],"operations":[],
              "config":{},"steps":[],"status":"DRAFT","missing":["steps"],
              "createdBy":1,"createdAt":"2026-12-15T12:05:00Z","updatedAt":"2026-12-15T12:05:00Z"}]""";

    /** 400: the scenario does not exist, or the user may not see it. */
    public static final String ERROR_REFERENCE = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"c5f29a07-83de-4b61-a7f4-1e6d0b8c3952",
             "details":[{"field":"references[1].id","message":"there is no SCENARIO 99 that you can use"}]}""";

    /** 400: a step uses a result that does not exist yet. */
    public static final String ERROR_STEP = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"9d3b7c15-60fe-4a82-b1c9-57e20a4f8d36",
             "details":[{"field":"steps[0].input","message":"there is no earlier step slow"}]}""";

    /** 404: no such use case, or it belongs to somebody else. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Use case not found: 42",
             "correlationId":"2f81d6b4-e97a-4c05-8b3d-a4c6f05e1d78","details":[]}""";

    /** {@code POST /usecases/{id}/runs}: the job. */
    public static final String RUN_JOB = """
            {"jobId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","type":"ML_USE_CASE","status":"PENDING",
             "createdAt":"2026-12-15T12:00:00Z"}""";

    /** One run with everything that came out. */
    public static final String RUN = """
            {"id":9,"useCaseId":2,"jobId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","status":"COMPLETED","userId":1,
             "config":{},"output":"difference",
             "steps":[{"step":{"name":"fast","kind":"SCENARIO","id":6},"status":"COMPLETED","scenarioRunId":17,
                       "outputs":[{"type":"SIGNAL","value":[1.12,1.13]}],"metrics":{},
                       "startedAt":"2026-12-15T12:00:00Z","finishedAt":"2026-12-15T12:00:00Z"},
                      {"step":{"name":"slow","kind":"SCENARIO","id":7},"status":"COMPLETED","scenarioRunId":18,
                       "outputs":[{"type":"SIGNAL","value":[1.11,1.11]}],"metrics":{},
                       "startedAt":"2026-12-15T12:00:00Z","finishedAt":"2026-12-15T12:00:01Z"},
                      {"step":{"name":"difference","kind":"RPN","input":["fast","slow"],"operation":"-"},
                       "status":"COMPLETED","outputs":[{"type":"SIGNAL","value":[0.01,0.02]}],"metrics":{},
                       "startedAt":"2026-12-15T12:00:01Z","finishedAt":"2026-12-15T12:00:01Z"},
                      {"step":{"name":"same","kind":"COMPARE","input":["fast","slow"],"params":{"tolerance":0.015}},
                       "status":"COMPLETED",
                       "comparison":{"equal":false,"differenceCount":1,"tolerance":0.015,
                                     "differences":[{"path":"outputs[0].value[1]","a":1.13,"b":1.11,"delta":0.02}]},
                       "startedAt":"2026-12-15T12:00:01Z","finishedAt":"2026-12-15T12:00:01Z"}],
             "startedAt":"2026-12-15T12:00:00Z","finishedAt":"2026-12-15T12:00:01Z"}""";

    /** {@code GET /usecases/{id}/runs}: the second step failed, so the third did not run. */
    public static final String RUNS = """
            {"items":[{"id":10,"useCaseId":2,"jobId":"5b1e84c6-72fd-4e09-9c3a-d0a6b7f21e53","status":"FAILED","userId":1,
                       "config":{},"output":"difference",
                       "steps":[{"step":{"name":"fast","kind":"SCENARIO","id":6},"status":"COMPLETED",
                                 "scenarioRunId":19,"metrics":{},"startedAt":"2026-12-15T12:10:00Z",
                                 "finishedAt":"2026-12-15T12:10:00Z"},
                                {"step":{"name":"slow","kind":"SCENARIO","id":7},"status":"FAILED","scenarioRunId":20,
                                 "error":{"code":"CONFLICT","status":409,
                                          "message":"Scenario 7 is not ready; missing: signal:12"},
                                 "startedAt":"2026-12-15T12:10:00Z","finishedAt":"2026-12-15T12:10:01Z"},
                                {"step":{"name":"difference","kind":"RPN","input":["fast","slow"],"operation":"-"},
                                 "status":"SKIPPED"}],
                       "error":{"code":"CONFLICT","status":409,
                                "message":"Step slow: Scenario 7 is not ready; missing: signal:12"},
                       "startedAt":"2026-12-15T12:10:00Z","finishedAt":"2026-12-15T12:10:01Z"}],
             "total":1,"offset":0,"limit":50}""";

    /** 409: a draft; the details say what is missing. */
    public static final String ERROR_NOT_READY = """
            {"code":"CONFLICT","status":409,"message":"Use case 3 is not ready; missing: steps",
             "correlationId":"b7e06d42-1f9c-4d38-a5b0-63c8f2e7194a",
             "details":[{"field":"steps","message":"is missing"}]}""";

    /** 404: the use case has no such run. */
    public static final String ERROR_NO_RUN = """
            {"code":"NOT_FOUND","status":404,"message":"Use case 2 has no run 99",
             "correlationId":"e4a1c903-5d76-4b2f-8e10-97f3b6d8c254","details":[]}""";

    private UseCaseExamples() {
    }
}
