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
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

/**
 * Every error leaves the server as an {@code ErrorDTO} (milestone B2): application errors, unexpected
 * errors and errors of Jakarta REST itself. Uses the test-only {@link ErrorCheckResource}.
 */
@QuarkusTest
class ErrorMappingTest {

    private static final String CORRELATION_ID = "7f3c2a90-1b4e-4c55-9d0e-2f6a8b1c3d4e";

    @Test
    void stackflowExceptionGivesErrorDtoWithCorrelationId() {
        given().header("X-Correlation-Id", CORRELATION_ID)
                .when().get("/api/v1/error-check/not-found")
                .then()
                .statusCode(404)
                .contentType(ContentType.JSON)
                .body("code", equalTo("NOT_FOUND"))
                .body("status", equalTo(404))
                .body("message", equalTo("Job 4711 does not exist"))
                .body("correlationId", equalTo(CORRELATION_ID));
    }

    @Test
    void engineNotInstalledGives503WithTheEngine() {
        given().when().get("/api/v1/error-check/engine")
                .then()
                .statusCode(503)
                .body("code", equalTo("ENGINE_NOT_INSTALLED"))
                .body("details", hasSize(1))
                .body("details[0].field", equalTo("engine"))
                .body("details[0].message", equalTo("pegasus"));
    }

    @Test
    void unprocessableResultGives422WithTheResult() {
        given().when().get("/api/v1/error-check/unprocessable")
                .then()
                .statusCode(422)
                .body("valid", equalTo(false))
                .body("errors[0]", equalTo("no sources found"));
    }

    @Test
    void unexpectedErrorGives500WithoutInternals() {
        given().when().get("/api/v1/error-check/unexpected")
                .then()
                .statusCode(500)
                .body("code", equalTo("INTERNAL_ERROR"))
                .body("message", containsString("correlationId"))
                .body(not(containsString("X-4711")))
                .body(not(containsString("IllegalStateException")));
    }

    @Test
    void unknownPathGivesErrorDto404() {
        given().when().get("/api/v1/no-such-endpoint")
                .then()
                .statusCode(404)
                .contentType(ContentType.JSON)
                .body("code", equalTo("NOT_FOUND"))
                .body("status", equalTo(404));
    }

    @Test
    void wrongMethodGivesErrorDto405() {
        given().when().delete("/api/v1/error-check/not-found")
                .then()
                .statusCode(405)
                .contentType(ContentType.JSON)
                .body("code", equalTo("VALIDATION_FAILED"))
                .body("status", equalTo(405));
    }
}
