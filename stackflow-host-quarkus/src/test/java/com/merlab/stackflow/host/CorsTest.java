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
package com.merlab.stackflow.host;

import static com.merlab.stackflow.host.TestAuth.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

/** {@code CorsFilter} (B3.3): FlowScope dev may call the API from the browser; other origins may not. */
@QuarkusTest
class CorsTest {

    private static final String FLOWSCOPE = "http://localhost:5173";

    @Test
    void preflightFromFlowScopeGives204WithCorsHeaders() {
        given().header("Origin", FLOWSCOPE)
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "Authorization, Content-Type")
                .when().options("/api/v1/json-check/login")
                .then()
                .statusCode(204)
                .header("Access-Control-Allow-Origin", FLOWSCOPE)
                .header("Access-Control-Allow-Methods", containsString("POST"))
                .header("Access-Control-Allow-Headers", containsString("Authorization"))
                .header("Access-Control-Max-Age", "3600")
                .header("X-Correlation-Id", notNullValue());
    }

    @Test
    void preflightFromOtherOriginGetsNoCorsHeaders() {
        given().header("Origin", "https://evil.example")
                .header("Access-Control-Request-Method", "DELETE")
                .when().options("/api/v1/json-check/login")
                .then()
                .statusCode(204)
                .header("Access-Control-Allow-Origin", nullValue());
    }

    @Test
    void normalResponseToFlowScopeAllowsTheOriginAndExposesTheCorrelationId() {
        given().header("Origin", FLOWSCOPE)
                .when().get("/api/v1/error-check/not-found")
                .then()
                .statusCode(404)
                .header("Access-Control-Allow-Origin", FLOWSCOPE)
                .header("Access-Control-Expose-Headers", "X-Correlation-Id, Location")
                .body("code", equalTo("NOT_FOUND"));
    }

    @Test
    void responseWithoutOriginHasNoCorsHeaders() {
        given().when().get("/api/v1/error-check/not-found")
                .then()
                .statusCode(404)
                .header("Access-Control-Allow-Origin", nullValue());
    }
}
