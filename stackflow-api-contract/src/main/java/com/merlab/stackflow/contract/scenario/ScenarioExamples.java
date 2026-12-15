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
