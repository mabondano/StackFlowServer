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

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.merlab.stackflow.adapter.jakarta.auth.AuthFilter;
import com.merlab.stackflow.security.JwtCodec;
import com.merlab.stackflow.security.JwtServiceBean;
import com.merlab.stackflow.security.LoginSession;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** FS6: the own password, a renewed login, and the end of the sessions from before. */
@QuarkusTest
class SessionsTest {

    private static final String NAME = "session-user";
    private static final String OLD = "Session-Test-2026";
    private static final String NEW = "Session-Test-2027";
    private static final String ME = "/api/v1/auth/me";
    private static final String REFRESH = "/api/v1/auth/refresh";
    private static final String PASSWORD = "/api/v1/users/me/password";

    private int id;
    private String token;

    @BeforeEach
    void createUser() {
        id = TestAuth.given().contentType(ContentType.JSON).body("{\"username\":\"" + NAME + "\",\"email\":\"" + NAME
                + "@merlab.local\",\"password\":\"" + OLD + "\",\"roles\":[\"VIEWER\"]}").when().post("/api/v1/users")
                .then().statusCode(201).extract().path("id");
        token = login(OLD).statusCode(200).extract().path("token");
    }

    @AfterEach
    void deleteUser() {
        TestAuth.given().when().delete("/api/v1/users/" + id).then().statusCode(204);
    }

    private static ValidatableResponse login(String password) {
        return RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + NAME + "\",\"password\":\"" + password + "\"}")
                .when().post("/api/v1/auth/login").then();
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private static ValidatableResponse change(RequestSpecification who, String current, String replacement) {
        return who.body("{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + replacement + "\"}")
                .when().put(PASSWORD).then();
    }

    @Test
    void everybodyChangesTheOwnPassword() {
        String second = login(OLD).extract().path("token");
        change(as(token), "not-my-password", NEW).statusCode(400).body("details[0].field", equalTo("currentPassword"));
        change(as(token), OLD, "short").statusCode(400).body("details[0].field", equalTo("newPassword"));
        as(second).when().get(ME).then().statusCode(200);

        String fresh = change(as(token), OLD, NEW).statusCode(200).body("roles", hasItem("VIEWER")).extract().path("token");

        as(fresh).when().get(ME).then().statusCode(200).body("username", equalTo(NAME));
        for (String old : List.of(token, second)) {
            as(old).when().get(ME).then().statusCode(401);
            as(old).when().post(REFRESH).then().statusCode(401);
        }
        login(OLD).statusCode(401);
        login(NEW).statusCode(200);
        TestAuth.given().when().get("/api/v1/history?entity=USER&limit=5").then().statusCode(200)
                .body("items.description", hasItem("password of user " + NAME + " changed"));
    }

    @Test
    void anAdminEndsTheSessionsToo() {
        TestAuth.given().contentType(ContentType.JSON).body("{\"email\":\"other-session@merlab.local\"}").when()
                .put("/api/v1/users/" + id).then().statusCode(200);
        as(token).when().get(ME).then().statusCode(200);
        TestAuth.given().contentType(ContentType.JSON).body("{\"password\":\"" + NEW + "\"}").when()
                .put("/api/v1/users/" + id).then().statusCode(200);
        as(token).when().get(ME).then().statusCode(401);
    }

    @Test
    void aLoginIsRenewedWithTheRolesOfToday() {
        TestAuth.given().contentType(ContentType.JSON).body("{\"roles\":[\"ANALYST\"]}").when()
                .put("/api/v1/users/" + id + "/roles").then().statusCode(200);
        String renewed = as(token).when().post(REFRESH).then().statusCode(200).body("roles", equalTo(List.of("ANALYST")))
                .extract().path("token");
        assertNotEquals(token, renewed);
        as(renewed).when().get(ME).then().statusCode(200);
        as(token).when().get(ME).then().statusCode(200);
        RestAssured.given().when().post(REFRESH).then().statusCode(401);

        JwtCodec codec = new JwtCodec(ConfigProvider.getConfig().getValue(JwtServiceBean.SECRET_KEY, String.class),
                Duration.ofHours(8), Duration.ofDays(9), java.time.Clock.systemUTC());
        String tooOld = codec.issue(NAME, List.of("VIEWER"),
                new LoginSession(Instant.now().minus(Duration.ofHours(25)), Long.MAX_VALUE)).token();
        as(tooOld).when().post(REFRESH).then().statusCode(401).body("message", containsString("too old"));
    }

    /** The key stays valid, but it is no login. */
    @Test
    void anApiKeyIsNoLogin() {
        TestAuth.given().contentType(ContentType.JSON).body("{\"roles\":[\"ANALYST\"]}").when()
                .put("/api/v1/users/" + id + "/roles").then().statusCode(200);
        String analyst = login(OLD).extract().path("token");
        String key = as(analyst).body("{\"name\":\"sessions\"}").when().post("/api/v1/api-keys").then().statusCode(201)
                .extract().path("secret");
        change(withKey(key), OLD, NEW).statusCode(403);
        withKey(key).when().post(REFRESH).then().statusCode(403);
        change(as(analyst), OLD, NEW).statusCode(200);
        withKey(key).when().get(ME).then().statusCode(200);
    }

    private static RequestSpecification withKey(String key) {
        return RestAssured.given().header(AuthFilter.API_KEY_HEADER, key).contentType(ContentType.JSON);
    }
}
