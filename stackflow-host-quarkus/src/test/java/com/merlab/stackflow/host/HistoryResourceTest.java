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
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /history} (C5.4) in the running application, with known entries of a user who was deleted. */
@QuarkusTest
class HistoryResourceTest {

    private static final String HISTORY = "/api/v1/history";
    private static final String USER = "history-reader-check";

    @Inject
    DataSource dataSource;

    private void sql(String statement) throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate(statement);
        }
    }

    @BeforeEach
    void insertEntries() throws SQLException {
        removeEntries();
        sql("INSERT INTO history (username, entity_type, entity_id, action, description, date) VALUES "
                + "('" + USER + "', NULL, NULL, 'LOGIN', NULL, '2026-12-01 08:00:00'), "
                + "('" + USER + "', 'PROJECT', 4, 'CREATE', 'project A created', '2026-12-01 09:00:00'), "
                + "('" + USER + "', 'PROJECT', 4, 'DELETE', 'project A deleted', '2026-12-02 09:00:00')");
    }

    @AfterEach
    void removeEntries() throws SQLException {
        sql("DELETE FROM history WHERE username = '" + USER + "'");
    }

    private static ValidatableResponse search(Map<String, ?> parameters) {
        return TestAuth.givenAs("AUDITOR").queryParam("user", USER).queryParams(parameters).when().get(HISTORY).then();
    }

    @Test
    void theNewestEntryComesFirst() {
        search(Map.of()).statusCode(200)
                .body("total", equalTo(3)).body("offset", equalTo(0)).body("limit", equalTo(50))
                .body("items.action", contains("DELETE", "CREATE", "LOGIN"))
                .body("items[0].date", equalTo("2026-12-02T09:00:00Z"))
                .body("items[0].username", equalTo(USER))
                .body("items[0]", not(hasKey("userId")))
                .body("items[2]", not(hasKey("entityType")));
    }

    @Test
    void everyFilterWorks() {
        search(Map.of("entity", "PROJECT")).statusCode(200).body("items.action", contains("DELETE", "CREATE"));
        search(Map.of("from", "2026-12-01T09:00:00Z", "to", "2026-12-02T09:00:00Z")).statusCode(200)
                .body("items.action", contains("CREATE"));
        search(Map.of("entity", "CONFIG")).statusCode(200).body("total", equalTo(0)).body("items.size()", equalTo(0));
        search(Map.of("entity", "", "from", "", "to", "")).statusCode(200).body("total", equalTo(3));
        search(Map.of("from", "0001-01-01T00:00:00Z", "to", "9999-12-31T00:00:00Z")).statusCode(200)
                .body("total", equalTo(3));
    }

    @Test
    void thePagesFollowEachOther() {
        search(Map.of("offset", 1, "limit", 1)).statusCode(200).body("total", equalTo(3))
                .body("items.action", contains("CREATE"));
    }

    @Test
    void wrongParametersAre400() {
        search(Map.of("from", "yesterday")).statusCode(400).body("details[0].field", equalTo("from"));
        search(Map.of("limit", 501)).statusCode(400).body("details[0].field", equalTo("limit"));
        search(Map.of("offset", -1)).statusCode(400).body("details[0].field", equalTo("offset"));
    }

    @Test
    void onlyForAnAuditorOrAdmin() {
        TestAuth.given().when().get(HISTORY).then().statusCode(200);
        TestAuth.givenAs("ANALYST").when().get(HISTORY).then().statusCode(403);
        RestAssured.given().when().get(HISTORY).then().statusCode(401);
    }

    @Test
    void theAnswerIsDocumented() {
        String get = "paths.'/stackflow/api/v1/history'.get.";
        RestAssured.given().queryParam("format", "json").when().get("/q/openapi").then().statusCode(200)
                .body(get + "responses.'200'.content.'application/json'.schema.properties.items.items.'$ref'",
                        equalTo("#/components/schemas/HistoryDTO"))
                .body(get + "responses.'200'.content.'application/json'.examples.page.value.total", equalTo(3))
                .body(get + "parameters.find { it.name == 'limit' }.schema.default", equalTo(50));
    }
}
