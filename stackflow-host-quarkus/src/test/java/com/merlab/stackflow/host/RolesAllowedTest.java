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

import static com.merlab.stackflow.host.TestAuth.givenAs;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** {@code @RolesAllowed} (C3.4) in the running application: {@code /users} is for ADMIN, {@code /info} for all roles. */
@QuarkusTest
class RolesAllowedTest {

    private static final String USERS = "/api/v1/users";

    @ParameterizedTest
    @ValueSource(strings = {"VIEWER", "ANALYST", "AUDITOR"})
    void usersIsForbiddenWithoutAdmin(String role) {
        givenAs(role).header("X-Correlation-Id", "roles-1").when().get(USERS)
                .then()
                .statusCode(403)
                .contentType(startsWith("application/json"))
                .header("X-Correlation-Id", "roles-1")
                .body("code", equalTo("FORBIDDEN"))
                .body("status", equalTo(403))
                .body("message", equalTo("Your role does not allow this call"))
                .body("correlationId", equalTo("roles-1"));
        // an id that does not exist: 403, not 404, and above all nothing is deleted or changed
        givenAs(role).when().get(USERS + "/999999").then().statusCode(403);
        givenAs(role).when().delete(USERS + "/999999").then().statusCode(403);
        givenAs(role).contentType(ContentType.JSON).body("{\"roles\":[\"ADMIN\"]}")
                .when().put(USERS + "/999999/roles").then().statusCode(403);
    }

    /** Roles come before validation (DISENO_CLASES_REST §4.5): a bad or broken body is 403 too, not 400. */
    @Test
    void theRoleIsCheckedBeforeTheBody() {
        for (String body : new String[] {"{\"username\":\"\"}", "{\"username\":"}) {
            givenAs("ANALYST").contentType(ContentType.JSON).body(body)
                    .when().post(USERS).then().statusCode(403).body("code", equalTo("FORBIDDEN"));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"VIEWER", "ANALYST", "AUDITOR", "ADMIN"})
    void infoIsForEveryRole(String role) {
        givenAs(role).when().get("/api/v1/info").then().statusCode(200);
    }

    @Test
    void adminMayAndOneOfSeveralRolesIsEnough() {
        givenAs("ADMIN").when().get(USERS).then().statusCode(200);
        givenAs("VIEWER", "ADMIN").when().get(USERS).then().statusCode(200);
    }

    /** Without login it stays 401: the AuthFilter answers before the roles. */
    @Test
    void withoutTokenItIsStill401() {
        RestAssured.given().when().get(USERS).then().statusCode(401).body("code", equalTo("UNAUTHORIZED"));
    }
}
