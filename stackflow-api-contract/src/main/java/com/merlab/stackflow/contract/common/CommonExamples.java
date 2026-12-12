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
package com.merlab.stackflow.contract.common;

/**
 * Real JSON examples of the common endpoints ({@code /health}, {@code /info}) and of {@link ErrorDTO}, for the
 * OpenAPI documentation ({@code @ExampleObject}) and for clients.
 *
 * <p>Compile-time constants, so they can be used in annotations. {@code CommonExamplesTest} reads each one into
 * its DTO and validates it: an example that does not match the contract breaks the build.</p>
 */
public final class CommonExamples {

    /** {@code GET /health/live}: the process answers. */
    public static final String HEALTH_LIVE = """
            {"status":"UP","components":[]}""";

    /** {@code GET /health/ready}: everything works; the optional engines are not installed, which is no failure. */
    public static final String HEALTH_READY_UP = """
            {"status":"UP","components":[
              {"name":"database","status":"UP"},
              {"name":"merlabcore","status":"UP"},
              {"name":"pegasus","status":"NOT_INSTALLED","detail":"merlab-rag is not part of this build"},
              {"name":"modelforge","status":"NOT_INSTALLED","detail":"built without the modelforge profile"}]}""";

    /** {@code GET /health/ready}: an engine is down, the database answers: still 200. */
    public static final String HEALTH_READY_DEGRADED = """
            {"status":"DEGRADED","components":[
              {"name":"database","status":"UP"},
              {"name":"merlabcore","status":"UP"},
              {"name":"pegasus","status":"DOWN","detail":"Ollama not reachable"}]}""";

    /** {@code GET /health/ready}: the database is down: 503. */
    public static final String HEALTH_READY_DOWN = """
            {"status":"DOWN","components":[
              {"name":"database","status":"DOWN","detail":"connection refused: localhost:3307"},
              {"name":"merlabcore","status":"UP"}]}""";

    /** {@code GET /info}: an installation with MerLabCore and without the optional engines. */
    public static final String INFO = """
            {"version":"2.0.0","buildTime":"2026-12-08T11:41:40Z",
             "engines":{"merlabcore":"UP","pegasus":"NOT_INSTALLED","modelforge":"NOT_INSTALLED"},
             "counts":{"rpnOperations":41,"algorithms":332,"examples":269}}""";

    /** Any endpoint: unexpected error, as the production server sends it (no internals, only the correlation id). */
    public static final String ERROR_INTERNAL = """
            {"code":"INTERNAL_ERROR","status":500,
             "message":"Internal server error. Quote the correlationId to find the cause in the server log.",
             "correlationId":"7f3c2a9e-4b1d-4e8a-9c55-2d0e6f1b8a34"}""";

    private CommonExamples() {
    }
}
