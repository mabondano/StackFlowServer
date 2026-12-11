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
import static org.hamcrest.Matchers.not;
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
                .body(info + "'200'" + json + "withMerLabCore.value.counts.algorithms", equalTo(307));
    }

    /**
     * C3.2: Swagger UI never shows a header parameter "Authorization"; the Bearer scheme gives it the "Authorize"
     * button, and {@code /auth/me} uses it. {@code /auth/login} needs no token.
     */
    @Test
    void theMeEndpointUsesTheBearerScheme() {
        String auth = "paths.'/stackflow/api/v1/auth/";
        given().queryParam("format", "json")
                .when().get("/q/openapi")
                .then()
                .statusCode(200)
                .body("components.securitySchemes.bearerAuth.type", equalTo("http"))
                .body("components.securitySchemes.bearerAuth.scheme", equalTo("bearer"))
                .body("components.securitySchemes.bearerAuth.bearerFormat", equalTo("JWT"))
                .body(auth + "me'.get.security[0]", hasKey("bearerAuth"))
                .body(auth + "me'.get", not(hasKey("parameters")))
                .body(auth + "login'.post", not(hasKey("security")))
                .body(auth + "login'.post.responses.'200'.content.'application/json'.examples.token.value.roles[0]",
                        equalTo("ANALYST"));
    }

    /** C3.3: every endpoint that needs a token carries the Bearer scheme and documents the 401; health does not. */
    @Test
    void protectedEndpointsShowTheLockAndThe401() {
        String paths = "paths.'/stackflow/api/v1/";
        String example = ".responses.'401'.content.'application/json'.examples.tokenInvalid.value.code";
        given().queryParam("format", "json")
                .when().get("/q/openapi")
                .then()
                .statusCode(200)
                .body(paths + "info'.get.security[0]", hasKey("bearerAuth"))
                .body(paths + "info'.get" + example, equalTo("UNAUTHORIZED"))
                .body(paths + "users'.get.security[0]", hasKey("bearerAuth"))
                .body(paths + "users'.post" + example, equalTo("UNAUTHORIZED"))
                .body(paths + "users/{id}'.delete" + example, equalTo("UNAUTHORIZED"))
                .body(paths + "users'.get.responses.'403'.content.'application/json'.examples.forbidden.value.code",
                        equalTo("FORBIDDEN"))
                .body(paths + "health/live'.get", not(hasKey("security")))
                .body(paths + "health/ready'.get", not(hasKey("security")));
    }

    /**
     * Swagger UI puts the example into the field: reading starts with admin, but changing and deleting must never
     * start with the id of a real user (10.12.2026: the old example 6 was one).
     */
    @Test
    void changingAndDeletingAUserHaveNoExampleId() {
        String user = "paths.'/stackflow/api/v1/users/{id}'.";
        given().queryParam("format", "json")
                .when().get("/q/openapi")
                .then()
                .statusCode(200)
                .body(user + "get.parameters[0]", hasKey("example"))
                .body(user + "put.parameters[0]", not(hasKey("example")))
                .body(user + "delete.parameters[0]", not(hasKey("example")))
                .body("paths.'/stackflow/api/v1/users/{id}/roles'.put.parameters[0]", not(hasKey("example")))
                .body("paths.'/stackflow/api/v1/auth/login'.post.requestBody.content.'application/json'"
                        + ".examples.admin.value.username", equalTo("admin"));
    }

    /** C3.5: programs may use X-API-Key instead of the login; deleting a key has no example id. */
    @Test
    void apiKeysAreDocumented() {
        String keys = "paths.'/stackflow/api/v1/api-keys";
        given().queryParam("format", "json")
                .when().get("/q/openapi")
                .then()
                .statusCode(200)
                .body("components.securitySchemes.apiKeyAuth.type", equalTo("apiKey"))
                .body("components.securitySchemes.apiKeyAuth.name", equalTo("X-API-Key"))
                .body("components.securitySchemes.apiKeyAuth.in", equalTo("header"))
                .body("paths.'/stackflow/api/v1/info'.get.security.size()", equalTo(2))
                .body("paths.'/stackflow/api/v1/info'.get.security[0]", hasKey("bearerAuth"))
                .body("paths.'/stackflow/api/v1/info'.get.security[1]", hasKey("apiKeyAuth"))
                .body(keys + "'.post.requestBody.content.'application/json'.examples.noExpiry.value.name",
                        equalTo("trading-bot"))
                .body(keys + "'.post.responses.'201'.content.'application/json'.examples.created.value.key.prefix",
                        equalTo("sfk_3f9a"))
                .body(keys + "/{id}'.delete.parameters[0]", not(hasKey("example")));
    }

    @Test
    void swaggerUiIsServed() {
        given().when().get("/q/swagger-ui/")
                .then()
                .statusCode(200)
                .contentType(containsString("text/html"))
                .body(containsString("/stackflow/swagger-login.js"))
                .body(containsString("/stackflow/swagger-algorithms.js"))
                .body(containsString("stackflowLogin(ui)"))
                // the JSON editor is open from the start, without "Try it out"
                .body(containsString("tryItOutEnabled: true"));
        // the login box is served without login
        given().when().get("/swagger-login.js").then().statusCode(200).body(containsString("function stackflowLogin(ui)"));
    }
}
