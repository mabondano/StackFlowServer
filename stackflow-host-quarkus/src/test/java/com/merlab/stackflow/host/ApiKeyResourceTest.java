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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.merlab.stackflow.contract.auth.ApiKeyExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@code /api-keys} and the header {@code X-API-Key} (C3.5) in the running application, on stackflowdb_test. The users of
 * the test are deleted at the end, and their keys with them.
 */
@QuarkusTest
class ApiKeyResourceTest {

    private static final String KEYS = "/api/v1/api-keys";
    private static final String USERS = "/api/v1/users";
    private static final String PASSWORD = "Api-Key-Test-2026";

    @Inject
    DataSource dataSource;

    private final List<Integer> users = new ArrayList<>();
    private int analyst;
    private String analystToken;

    @BeforeEach
    void createAnalyst() {
        analyst = createUser("key-analyst", "ANALYST");
        analystToken = login("key-analyst");
    }

    @AfterEach
    void deleteUsers() {
        users.forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
    }

    private int createUser(String name, String role) {
        int id = TestAuth.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"email\":\"" + name + "@merlab.local\",\"password\":\"" + PASSWORD
                        + "\",\"roles\":[\"" + role + "\"]}")
                .when().post(USERS).then().statusCode(201).extract().path("id");
        users.add(id);
        return id;
    }

    private static String login(String name) {
        return RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post("/api/v1/auth/login").then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token);
    }

    private static RequestSpecification withKey(String secret) {
        return RestAssured.given().header("X-API-Key", secret);
    }

    private static JsonPath create(String token, String body) {
        return as(token).contentType(ContentType.JSON).body(body).when().post(KEYS)
                .then().statusCode(201).extract().jsonPath();
    }

    @Test
    void aKeyWorksInsteadOfALoginUntilItIsDeleted() {
        JsonPath created = create(analystToken, ApiKeyExamples.CREATE);
        String secret = created.getString("secret");
        int id = created.getInt("key.id");
        assertEquals(secret.substring(0, 8), created.getString("key.prefix"));

        // the list never shows the secret, and the key is not used yet
        as(analystToken).when().get(KEYS).then().statusCode(200)
                .body("id", hasItem(id))
                .body("[0].lastUsedAt", nullValue())
                .body(not(containsString(secret)));

        // the machine acts as the analyst: own identity, own roles
        withKey(secret).when().get("/api/v1/auth/me").then().statusCode(200)
                .body("username", equalTo("key-analyst")).body("roles", hasItem("ANALYST"));
        withKey(secret).when().get("/api/v1/info").then().statusCode(200);
        withKey(secret).when().get(USERS).then().statusCode(403).body("code", equalTo("FORBIDDEN"));
        as(analystToken).when().get(KEYS).then()
                .body("[0].lastUsedAt", matchesPattern("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9:]{5,8}Z"));

        as(analystToken).when().delete(KEYS + "/" + id).then().statusCode(204);
        withKey(secret).when().get("/api/v1/info").then().statusCode(401)
                .body("message", equalTo("Invalid or expired API key"));
        as(analystToken).when().delete(KEYS + "/" + id).then().statusCode(404);
    }

    /** A key has the roles its owner has now, not those of the day it was created. */
    @Test
    void aKeyFollowsTheRolesOfItsOwner() {
        String secret = create(analystToken, ApiKeyExamples.CREATE).getString("secret");
        TestAuth.given().contentType(ContentType.JSON).body("{\"roles\":[\"ADMIN\"]}")
                .when().put(USERS + "/" + analyst + "/roles").then().statusCode(200);
        withKey(secret).when().get(USERS).then().statusCode(200);
    }

    @Test
    void unknownAndExpiredKeysAre401() throws SQLException {
        withKey("sfk_this-key-was-never-created").header("X-Correlation-Id", "key-1").when().get("/api/v1/info")
                .then().statusCode(401)
                .body("code", equalTo("UNAUTHORIZED"))
                .body("message", equalTo("Invalid or expired API key"))
                .body("correlationId", equalTo("key-1"));
        withKey("").when().get("/api/v1/info").then().statusCode(401);

        JsonPath created = create(analystToken, ApiKeyExamples.CREATE_EXPIRING);
        withKey(created.getString("secret")).when().get("/api/v1/info").then().statusCode(200);
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "UPDATE api_keys SET expires_at = UTC_TIMESTAMP() - INTERVAL 1 MINUTE WHERE id = ?")) {
            ps.setInt(1, created.getInt("key.id"));
            assertEquals(1, ps.executeUpdate());
        }
        withKey(created.getString("secret")).when().get("/api/v1/info").then().statusCode(401);
    }

    /** The database has the hash, never the secret, and the times in UTC. */
    @Test
    void theDatabaseHasOnlyTheHashAndUtcTimes() throws SQLException {
        JsonPath created = create(analystToken, ApiKeyExamples.CREATE_EXPIRING);
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT key_hash, prefix, CAST(expires_at AS CHAR), "
                        + "ABS(TIMESTAMPDIFF(SECOND, created_at, UTC_TIMESTAMP())) FROM api_keys WHERE id = ?")) {
            ps.setInt(1, created.getInt("key.id"));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                assertNotNull(rs.getString(1));
                assertEquals(64, rs.getString(1).length());
                assertEquals(created.getString("key.prefix"), rs.getString(2));
                assertEquals("2030-12-31 23:00:00", rs.getString(3));
                assertEquals(true, rs.getInt(4) < 60, "createdAt is now, in UTC");
            }
        }
        assertEquals("2030-12-31T23:00:00Z", created.getString("key.expiresAt"));
    }

    @Test
    void aBadRequestNamesItsField() {
        for (String expiry : new String[] {"2020-01-01T00:00:00Z", "tomorrow"}) {
            as(analystToken).contentType(ContentType.JSON)
                    .body("{\"name\":\"old\",\"expiresAt\":\"" + expiry + "\"}")
                    .when().post(KEYS).then().statusCode(400)
                    .body("code", equalTo("VALIDATION_FAILED"))
                    .body("details[0].field", equalTo("expiresAt"));
        }
        as(analystToken).contentType(ContentType.JSON).body("{\"name\":\"\"}")
                .when().post(KEYS).then().statusCode(400).body("details[0].field", equalTo("name"));
    }

    @Test
    void keysOfOthersAreInvisibleButAnAdminMayDeleteThem() {
        int id = create(analystToken, ApiKeyExamples.CREATE).getInt("key.id");
        createUser("key-viewer", "VIEWER");
        String viewer = login("key-viewer");
        as(viewer).when().get(KEYS).then().statusCode(200).body("size()", equalTo(0));
        as(viewer).when().delete(KEYS + "/" + id).then().statusCode(404)
                .body("message", equalTo("API key not found: " + id));
        createUser("key-admin", "ADMIN");
        as(login("key-admin")).when().delete(KEYS + "/" + id).then().statusCode(204);
    }

    /** A login wins: a bad token is not rescued by a good key. */
    @Test
    void withBothHeadersTheLoginCounts() {
        String secret = create(analystToken, ApiKeyExamples.CREATE).getString("secret");
        withKey(secret).header("Authorization", "Bearer not.a.token").when().get("/api/v1/info")
                .then().statusCode(401).body("message", equalTo("Missing, invalid or expired token"));
        RestAssured.given().when().get(KEYS).then().statusCode(401).body("correlationId", notNullValue());
    }
}
