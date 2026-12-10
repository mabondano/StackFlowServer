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

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.user.UserSettingExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * {@code /users/me/settings} (C4.1) in the running application, on stackflowdb_test. The users of the test are deleted at
 * the end, and their settings with them.
 */
@QuarkusTest
class UserSettingResourceTest {

    private static final String SETTINGS = "/api/v1/users/me/settings";
    private static final String USERS = "/api/v1/users";
    private static final String PASSWORD = "Settings-Test-2026";

    @Inject
    DataSource dataSource;

    private final List<Integer> users = new ArrayList<>();

    @AfterEach
    void deleteUsers() throws SQLException {
        for (int id : users) {
            TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204);
            assertEquals(0, rows(id), "the settings go with the user");
        }
    }

    private int rows(int user) throws SQLException {
        try (Connection c = dataSource.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM user_settings WHERE user_id = ?")) {
            ps.setInt(1, user);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Creates a VIEWER (the lowest role) and returns the token. */
    private String viewer(String name) {
        users.add(TestAuth.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"email\":\"" + name + "@merlab.local\",\"password\":\"" + PASSWORD
                        + "\",\"roles\":[\"VIEWER\"]}")
                .when().post(USERS).then().statusCode(201).extract().path("id"));
        return RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post("/api/v1/auth/login").then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    @Test
    void theExamplesOfSwaggerWork() throws SQLException {
        String token = viewer("settings-viewer");
        as(token).when().get(SETTINGS).then().statusCode(200).body("size()", equalTo(0));

        as(token).body(UserSettingExamples.SAVE).when().put(SETTINGS).then().statusCode(200)
                .body("key", contains("charts.max-points", "dashboard.layout", "trading.demo_only", "ui.theme"))
                .body("type", contains("NUMBER", "JSON", "BOOLEAN", "STRING"))
                .body("[1].value", equalTo("{\"columns\":3}"));

        // one more key: the others stay
        String updatedAt = as(token).body(UserSettingExamples.SAVE_ONE).when().put(SETTINGS).then().statusCode(200)
                .body("size()", equalTo(5))
                .body("[3].key", equalTo("ui.language"))
                .body("[3].type", equalTo("STRING"))
                .extract().path("[3].updatedAt");
        assertTrue(Duration.between(Instant.parse(updatedAt), Instant.now()).abs().toMinutes() < 2,
                "now, in UTC: " + updatedAt);

        // the same key again: replaced, not a second row
        as(token).body("[{\"key\":\"ui.theme\",\"value\":\"light\"}]").when().put(SETTINGS).then().statusCode(200)
                .body("[4].value", equalTo("light"));
        assertEquals(5, rows(users.get(0)));
    }

    @Test
    void everybodySeesOnlyTheOwnSettings() {
        String first = viewer("settings-first");
        String second = viewer("settings-second");
        as(first).body(UserSettingExamples.SAVE).when().put(SETTINGS).then().statusCode(200);
        as(second).when().get(SETTINGS).then().statusCode(200).body("size()", equalTo(0));
        RestAssured.given().when().get(SETTINGS).then().statusCode(401);
    }

    /** One wrong entry: 400 with its field, and the good one is not stored either. */
    @Test
    void aWrongEntryIs400AndNothingIsSaved() {
        String token = viewer("settings-wrong");
        for (String[] wrong : new String[][] {
            {"{\"key\":\"ui theme\",\"value\":\"x\"}", "key"},
            {"{\"key\":\"ui.theme\",\"value\":\"x\",\"type\":\"TEXT\"}", "type"},
            {"{\"key\":\"notes\",\"value\":\"" + "x".repeat(65_536) + "\"}", "value"}}) {
            as(token).body("[{\"key\":\"ui.language\",\"value\":\"es\"}," + wrong[0] + "]").when().put(SETTINGS)
                    .then().statusCode(400)
                    .body("code", equalTo("VALIDATION_FAILED"))
                    .body("details[0].field", equalTo(wrong[1]));
        }
        as(token).body("[null]").when().put(SETTINGS).then().statusCode(400);
        as(token).when().get(SETTINGS).then().body("size()", equalTo(0));
    }
}
