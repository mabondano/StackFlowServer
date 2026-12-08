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

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

/** OpenAPI document and Swagger UI (B4.3), under the Quarkus tools path {@code /stackflow/q}. */
@QuarkusTest
class OpenApiTest {

    @Test
    void openApiDocumentDescribesTheApi() {
        given().queryParam("format", "json")
                .when().get("/q/openapi")
                .then()
                .statusCode(200)
                .body("openapi", notNullValue())
                .body("info.title", equalTo("StackFlowServer API"))
                .body("info.license.name", equalTo("Apache License 2.0"))
                .body("paths", hasKey("/stackflow/api/v1/health/live"))
                .body("paths", hasKey("/stackflow/api/v1/health/ready"))
                .body("paths", hasKey("/stackflow/api/v1/info"));
    }

    /** B4.4: the real examples are in the document as JSON objects, not as text. */
    @Test
    void endpointsCarryRealExamples() {
        String ready = "paths.'/stackflow/api/v1/health/ready'.get.responses.";
        String info = "paths.'/stackflow/api/v1/info'.get.responses.";
        String json = ".content.'application/json'.examples.";
        given().queryParam("format", "json")
                .when().get("/q/openapi")
                .then()
                .statusCode(200)
                .body("paths.'/stackflow/api/v1/health/ready'.get.tags", hasItem("Health"))
                .body(ready + "'200'" + json + "up.value.status", equalTo("UP"))
                .body(ready + "'200'" + json + "degraded.value.status", equalTo("DEGRADED"))
                .body(ready + "'503'" + json + "down.value.components[0].status", equalTo("DOWN"))
                .body(ready + "'500'" + json + "internalError.value.code", equalTo("INTERNAL_ERROR"))
                .body("paths.'/stackflow/api/v1/health/live'.get.responses.'200'" + json + "up.value.status",
                        equalTo("UP"))
                .body(info + "'200'" + json + "withMerLabCore.value.engines.pegasus", equalTo("NOT_INSTALLED"))
                .body(info + "'200'" + json + "withMerLabCore.value.counts.algorithms", equalTo(737));
    }

    @Test
    void swaggerUiIsServed() {
        given().when().get("/q/swagger-ui/")
                .then()
                .statusCode(200)
                .contentType(containsString("text/html"));
    }
}
