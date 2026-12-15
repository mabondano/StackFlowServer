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

/** Real JSON examples of {@code /usecases} (GSM8.3, steps GSM10.3), for the OpenAPI documentation and for clients. */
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
                      {"name":"stored","kind":"SAVE","input":["spectrum"],"operation":"signal:Voice spectrum"}],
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

    private UseCaseExamples() {
    }
}
