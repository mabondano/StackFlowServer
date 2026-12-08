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
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

/**
 * JSON settings of the REST API (step B1.2): records in both directions, null fields left out,
 * an unknown field answered with 400. Uses the test-only {@link JsonCheckResource}.
 */
@QuarkusTest
class JsonSettingsTest {

    @Test
    void recordIsWrittenWithoutNullFields() {
        given()
                .when().get("/api/v1/json-check/error")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("code", equalTo("JOB_NOT_FOUND"))
                .body("status", equalTo(404))
                .body("message", equalTo("Job 4711 does not exist"))
                .body("$", not(hasKey("correlationId")))
                .body("$", not(hasKey("details")));
    }

    @Test
    void recordIsRead() {
        given()
                .contentType(ContentType.JSON)
                .body("{\"username\":\"merly\",\"password\":\"s3cret-Pass\"}")
                .when().post("/api/v1/json-check/login")
                .then()
                .statusCode(200)
                .body(equalTo("merly"));
    }

    @Test
    void unknownFieldIsRejectedWith400() {
        given()
                .contentType(ContentType.JSON)
                .body("{\"username\":\"merly\",\"password\":\"s3cret-Pass\",\"role\":\"ADMIN\"}")
                .when().post("/api/v1/json-check/login")
                .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("code", equalTo("VALIDATION_FAILED"))
                .body("details[0].field", equalTo("role"))
                .body("details[0].message", equalTo("unknown field"));
    }

    @Test
    void brokenJsonGivesErrorDto400() {
        given()
                .contentType(ContentType.JSON)
                .body("{\"username\":")
                .when().post("/api/v1/json-check/login")
                .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("code", equalTo("VALIDATION_FAILED"))
                .body("status", equalTo(400));
    }
}
