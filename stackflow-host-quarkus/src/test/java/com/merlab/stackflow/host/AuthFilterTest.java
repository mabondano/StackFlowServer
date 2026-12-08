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
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@code AuthFilter} (C3.3) in the running application: health and login are public, everything else of the API
 * needs a valid token; without one the answer is 401 {@code UNAUTHORIZED} as ErrorDTO with
 * {@code WWW-Authenticate: Bearer}.
 */
@QuarkusTest
class AuthFilterTest {

    private static final String INFO = "/api/v1/info";

    @Test
    void healthAndLoginNeedNoToken() {
        given().when().get("/api/v1/health/live").then().statusCode(200);
        given().when().get("/api/v1/health/ready").then().statusCode(200);
        given().contentType("application/json").body("{\"username\":\"nobody\",\"password\":\"x\"}")
                .when().post("/api/v1/auth/login")
                .then().statusCode(401).body("message", equalTo("Invalid user name or password"));
    }

    @Test
    void withoutTokenTheApiAnswers401() {
        given().header("X-Correlation-Id", "auth-filter-1")
                .when().get(INFO)
                .then()
                .statusCode(401)
                .header("WWW-Authenticate", "Bearer")
                .header("X-Correlation-Id", "auth-filter-1")
                .body("code", equalTo("UNAUTHORIZED"))
                .body("status", equalTo(401))
                .body("message", equalTo("Missing, invalid or expired token"))
                .body("correlationId", equalTo("auth-filter-1"));
        given().when().get("/api/v1/users").then().statusCode(401);
        given().when().get("/api/v1/health").then().statusCode(401);
    }

    @Test
    void forgedExpiredOrBrokenTokensAre401() {
        String forged = TestAuth.codec("another-secret-that-the-server-does-not-know-0123", Duration.ofHours(1))
                .issue("intruder", List.of("ADMIN")).token();
        Clock lastYear = Clock.fixed(Instant.now().minus(Duration.ofDays(365)), ZoneOffset.UTC);
        String expired = TestAuth.codec(
                org.eclipse.microprofile.config.ConfigProvider.getConfig().getValue("stackflow.jwt.secret", String.class),
                Duration.ofHours(8), lastYear).issue(TestAuth.USERNAME, List.of("ADMIN")).token();
        for (String header : new String[] {"Bearer " + forged, "Bearer " + expired, "Bearer not.a.token", "Bearer ",
            "Basic dGVzdDp0ZXN0", TestAuth.token()}) {
            given().header("Authorization", header).when().get(INFO).then().statusCode(401)
                    .body("code", equalTo("UNAUTHORIZED"));
        }
    }

    @Test
    void aValidTokenOpensTheApi() {
        TestAuth.given().when().get(INFO).then().statusCode(200).body("version", notNullValue());
    }

    /** Unknown paths: 401 without token (strangers learn nothing about the paths), 404 with one. */
    @Test
    void unknownPathsNeedATokenToo() {
        given().when().get("/api/v1/no-such-endpoint").then().statusCode(401);
        TestAuth.given().when().get("/api/v1/no-such-endpoint").then().statusCode(404)
                .body("code", equalTo("NOT_FOUND"));
    }
}
