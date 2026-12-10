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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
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

/** The history (C5.3) in the running application: real calls, real table {@code history} of stackflowdb_test. */
@QuarkusTest
class HistoryTest {

    private static final String USER = "history-check";
    private static final String PASSWORD = "H1story-Check-2026";

    @Inject
    DataSource dataSource;

    @BeforeEach
    @AfterEach
    void removeTestData() throws SQLException {
        update("DELETE FROM user_roles WHERE user_id IN (SELECT id FROM users WHERE username = ?)", USER);
        update("DELETE FROM projects WHERE owner_id IN (SELECT id FROM users WHERE username = ?)", USER);
        update("DELETE FROM users WHERE username = ?", USER);
        update("DELETE FROM history WHERE username = ?", USER);
        update("DELETE FROM history WHERE description LIKE ?", "%" + USER + "%");
    }

    private void update(String sql, String value) throws SQLException {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, value);
            ps.executeUpdate();
        }
    }

    /** The entries of a user as "has user_id | entity_type | action | description". */
    private List<String> entries(String username, String description) throws SQLException {
        List<String> rows = new ArrayList<>();
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT user_id IS NOT NULL, entity_type, action, description FROM history "
                        + "WHERE username = ? AND COALESCE(description, '') LIKE ? ORDER BY id")) {
            ps.setString(1, username);
            ps.setString(2, description);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(rs.getBoolean(1) + "|" + rs.getString(2) + "|" + rs.getString(3) + "|" + rs.getString(4));
                }
            }
        }
        return rows;
    }

    private static int createUser() {
        return TestAuth.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + USER + "\",\"email\":\"history-check@merlab.local\",\"password\":\""
                        + PASSWORD + "\",\"roles\":[\"ANALYST\"]}")
                .when().post("/api/v1/users").then().statusCode(201).extract().path("id");
    }

    @Test
    void theEntriesStayWhenTheUserIsDeleted() throws SQLException {
        int id = createUser();
        String token = RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + USER + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post("/api/v1/auth/login").then().statusCode(200).extract().path("token");
        int project = RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body("{\"name\":\"History check\"}")
                .when().post("/api/v1/projects").then().statusCode(201).extract().path("id");
        RestAssured.given().header("Authorization", "Bearer " + token)
                .when().delete("/api/v1/projects/" + project).then().statusCode(204);
        assertEquals(List.of("true|null|LOGIN|null", "true|PROJECT|CREATE|project History check created",
                "true|PROJECT|DELETE|project History check deleted"),
                entries(USER, "%"));

        TestAuth.given().when().delete("/api/v1/users/" + id).then().statusCode(204);
        assertEquals(List.of("false|null|LOGIN|null", "false|PROJECT|CREATE|project History check created",
                "false|PROJECT|DELETE|project History check deleted"),
                entries(USER, "%"), "the name stays, the user is gone");
        assertEquals(List.of("false|USER|CREATE|user history-check created with roles ANALYST",
                "false|USER|DELETE|user history-check deleted"), entries(TestAuth.USERNAME, "%" + USER + "%"));
    }

    /** A refused change leaves no trace, and no entry ever has a password. */
    @Test
    void onlyRealChangesAreStoredAndNeverAPassword() throws SQLException {
        int id = createUser();
        TestAuth.given().contentType(ContentType.JSON).body("{\"roles\":[\"ANALYST\",\"ROOT\"]}")
                .when().put("/api/v1/users/" + id + "/roles").then().statusCode(400);
        TestAuth.given().contentType(ContentType.JSON).body("{\"password\":\"An0ther-" + PASSWORD + "\"}")
                .when().put("/api/v1/users/" + id).then().statusCode(200);
        List<String> entries = entries(TestAuth.USERNAME, "%" + USER + "%");
        assertEquals(List.of("false|USER|CREATE|user history-check created with roles ANALYST",
                "false|USER|UPDATE|password of user history-check changed"), entries);
        assertFalse(entries.toString().contains(PASSWORD));
    }
}
