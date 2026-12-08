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
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

/** {@code CorrelationIdFilter} (B3.1): every response carries {@code X-Correlation-Id}; the log sees it too. */
@QuarkusTest
class CorrelationIdTest {

    private static final String UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
    private static final String CLIENT_ID = "flowscope.run_42";

    @Test
    void clientIdIsSentBackAndPutInTheMdc() {
        given().header("X-Correlation-Id", CLIENT_ID)
                .when().get("/api/v1/correlation-check")
                .then()
                .statusCode(200)
                .header("X-Correlation-Id", CLIENT_ID)
                .body(equalTo(CLIENT_ID));
    }

    @Test
    void missingIdIsCreated() {
        Response response = given().when().get("/api/v1/correlation-check");

        String id = response.getHeader("X-Correlation-Id");
        response.then().statusCode(200).header("X-Correlation-Id", matchesPattern(UUID_PATTERN));
        assertEquals(id, response.asString(), "the MDC has the same id as the response");
    }

    @Test
    void unsafeIdIsReplaced() {
        given().header("X-Correlation-Id", "abc FAKE LOG LINE")
                .when().get("/api/v1/correlation-check")
                .then()
                .header("X-Correlation-Id", matchesPattern(UUID_PATTERN));
    }

    @Test
    void errorBodyAndHeaderShareTheCreatedId() {
        Response response = given().when().get("/api/v1/no-such-endpoint");

        response.then()
                .statusCode(404)
                .header("X-Correlation-Id", matchesPattern(UUID_PATTERN))
                .body("correlationId", equalTo(response.getHeader("X-Correlation-Id")));
    }

    @Test
    void applicationErrorCarriesTheClientId() {
        given().header("X-Correlation-Id", CLIENT_ID)
                .when().get("/api/v1/error-check/not-found")
                .then()
                .statusCode(404)
                .header("X-Correlation-Id", CLIENT_ID)
                .body("correlationId", equalTo(CLIENT_ID));
    }
}
