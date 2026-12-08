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

    @Test
    void swaggerUiIsServed() {
        given().when().get("/q/swagger-ui/")
                .then()
                .statusCode(200)
                .contentType(containsString("text/html"));
    }
}
