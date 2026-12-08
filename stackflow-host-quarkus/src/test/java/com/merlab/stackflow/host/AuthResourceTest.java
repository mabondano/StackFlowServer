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
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;

import com.merlab.stackflow.contract.auth.AuthExamples;
import com.merlab.stackflow.contract.user.UserExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@code /auth} (C3.2; since C3.3 the token is checked by the {@code AuthFilter}) in the running application, on stackflowdb_test: the user of {@link UserExamples#CREATE}
 * (grace, ANALYST) logs in with the password of {@link AuthExamples#LOGIN}. The user is deleted again.
 */
@QuarkusTest
class AuthResourceTest {

    private static final String USERS = "/api/v1/users";
    private static final String LOGIN = "/api/v1/auth/login";
    private static final String ME = "/api/v1/auth/me";

    private Integer created;

    @BeforeEach
    void createGrace() {
        created = TestAuth.given().contentType(ContentType.JSON).body(UserExamples.CREATE)
                .when().post(USERS)
                .then().statusCode(201)
                .extract().path("id");
    }

    @AfterEach
    void deleteGrace() {
        TestAuth.given().when().delete(USERS + "/" + created).then().statusCode(204);
    }

    @Test
    void loginGivesATokenAndMeTheUserBehindIt() {
        String token = given().contentType(ContentType.JSON).body(AuthExamples.LOGIN)
                .when().post(LOGIN)
                .then()
                .statusCode(200)
                .body("token", matchesPattern("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+"))
                .body("expiresAt", matchesPattern("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9:.]+Z"))
                .body("roles", contains("ANALYST"))
                .extract().path("token");
        given().header("Authorization", "Bearer " + token)
                .when().get(ME)
                .then()
                .statusCode(200)
                .body("id", equalTo(created))
                .body("username", equalTo("grace"))
                .body("email", equalTo("grace.hopper@merlab.local"))
                .body("roles", contains("ANALYST"))
                .body(not(containsString("password")));
    }

    @Test
    void aWrongPasswordAndAnUnknownUserGetTheSame401() {
        for (String body : new String[] {
            "{\"username\":\"grace\",\"password\":\"wrong-password-1\"}",
            "{\"username\":\"nobody\",\"password\":\"C0bol-Compiler-1959\"}"}) {
            given().contentType(ContentType.JSON).body(body)
                    .when().post(LOGIN)
                    .then()
                    .statusCode(401)
                    .body("code", equalTo("UNAUTHORIZED"))
                    .body("message", equalTo("Invalid user name or password"))
                    .body("correlationId", notNullValue());
        }
    }

    @Test
    void meWithoutAValidTokenIs401() {
        given().when().get(ME).then().statusCode(401).body("code", equalTo("UNAUTHORIZED"))
                .body("message", equalTo("Missing, invalid or expired token"));
        given().header("Authorization", "Bearer not.a.token").when().get(ME).then().statusCode(401);
        given().header("Authorization", "Basic Z3JhY2U6eA==").when().get(ME).then().statusCode(401);
        // a valid token whose user does not exist (TestAuth's test-admin)
        TestAuth.given().when().get(ME).then().statusCode(401)
                .body("message", equalTo("Missing, invalid or expired token"));
    }

    @Test
    void aBrokenBodyIs400() {
        given().contentType(ContentType.JSON).body("{\"username\":\"grace\",\"password\":\"\"}")
                .when().post(LOGIN)
                .then().statusCode(400).body("code", equalTo("VALIDATION_FAILED"))
                .body("details[0].field", equalTo("password"));
        given().contentType(ContentType.JSON).body("{\"username\":")
                .when().post(LOGIN)
                .then().statusCode(400).body("code", equalTo("VALIDATION_FAILED"))
                .body("message", equalTo("HTTP 400 Bad Request"));
    }
}
