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
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import com.merlab.stackflow.contract.admin.ConfigExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** {@code /admin/config} (C5.2) in the running application, on stackflowdb_test. */
@QuarkusTest
class ConfigResourceTest {

    private static final String CONFIG = "/api/v1/admin/config";
    private static final String CORS = CONFIG + "/stackflow.cors.origins";
    private static final String NEW_ORIGIN = "https://flowscope.merlab.local";

    @Inject
    DataSource dataSource;

    private void sql(String statement) throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate(statement);
        }
    }

    @AfterEach
    void removeEntries() throws SQLException {
        TestAuth.given().when().delete(CORS); // through the API, so the server forgets it too
        sql("DELETE FROM config WHERE `key` = 'old.password'");
    }

    private static void assertOrigin(String allowed) {
        RestAssured.given().header("Origin", NEW_ORIGIN).when().get("/api/v1/health/live").then().statusCode(200)
                .header("Access-Control-Allow-Origin", allowed == null ? nullValue() : equalTo(allowed));
    }

    @Test
    void aSavedEntryWorksAtOnceUntilItIsDeleted() {
        assertOrigin(null);
        TestAuth.given().contentType(ContentType.JSON).body(ConfigExamples.SAVE_CORS_TWO).when().put(CORS)
                .then().statusCode(200)
                .body("key", equalTo("stackflow.cors.origins"))
                .body("updatedAt.endsWith('Z')", equalTo(true));
        assertOrigin(NEW_ORIGIN);
        TestAuth.given().when().get(CONFIG).then().statusCode(200).body("key", hasItem("stackflow.cors.origins"));

        TestAuth.given().contentType(ContentType.JSON).body(ConfigExamples.SAVE_CORS).when().put(CORS)
                .then().statusCode(200).body("value", equalTo("http://localhost:5173"));
        assertOrigin(null);

        TestAuth.given().when().delete(CORS).then().statusCode(204);
        TestAuth.given().when().get(CONFIG).then().body("key", not(hasItem("stackflow.cors.origins")));
        TestAuth.given().when().delete(CORS).then().statusCode(404)
                .body("message", equalTo("Configuration entry not found: stackflow.cors.origins"));
    }

    @Test
    void differentKeysAndSecretsAre400() {
        TestAuth.given().contentType(ContentType.JSON).body(ConfigExamples.SAVE_CORS).when().put(CONFIG + "/other.key")
                .then().statusCode(400).body("details[0].field", equalTo("key"));
        TestAuth.given().contentType(ContentType.JSON).body("{\"key\":\"mail.password\",\"value\":\"x\"}")
                .when().put(CONFIG + "/mail.password").then().statusCode(400)
                .body("details[0].message",
                        equalTo("secrets are not stored here, but in config/stackflow.local.properties"));
    }

    /** A secret that v1 left in the table is never shown. */
    @Test
    void anOldSecretIsHidden() throws SQLException {
        sql("INSERT INTO config (`key`, `value`) VALUES ('old.password', 'v1-secret')");
        TestAuth.given().when().get(CONFIG).then().statusCode(200)
                .body("find { it.key == 'old.password' }.value", equalTo("***"));
    }

    @Test
    void onlyForAnAdmin() {
        TestAuth.givenAs("ANALYST").when().get(CONFIG).then().statusCode(403);
        TestAuth.givenAs("AUDITOR").when().delete(CORS).then().statusCode(403);
        RestAssured.given().when().get(CONFIG).then().statusCode(401);
    }
}
