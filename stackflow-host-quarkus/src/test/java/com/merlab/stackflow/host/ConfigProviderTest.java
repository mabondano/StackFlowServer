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
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.application.config.ConfigKeys;
import com.merlab.stackflow.application.config.ConfigService;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** {@code ConfigServiceBean} (C5.1) in the running application: table of stackflowdb_test, real properties, CORS. */
@QuarkusTest
class ConfigProviderTest {

    private static final String LIVE = "/api/v1/health/live";
    private static final String ALLOWED = "Access-Control-Allow-Origin";
    private static final String NEW_ORIGIN = "https://flowscope.merlab.local";

    @Inject
    ConfigService config;

    @Inject
    DataSource dataSource;

    private void sql(String statement) throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate(statement);
        }
        config.reload();
    }

    @AfterEach
    void removeEntries() throws SQLException {
        sql("DELETE FROM config WHERE `key` IN ('stackflow.cors.origins', 'stackflow.jwt.expiry')");
    }

    /** The change works at once, without a restart, and also on the network thread where the filter runs. */
    @Test
    void theTableChangesTheAllowedOriginsOfTheRunningServer() throws SQLException {
        given().header("Origin", NEW_ORIGIN).when().get(LIVE).then().header(ALLOWED, nullValue());
        sql("INSERT INTO config (`key`, `value`, type) VALUES ('stackflow.cors.origins', 'http://localhost:5173, "
                + NEW_ORIGIN + "', 'STRING')");
        given().header("Origin", NEW_ORIGIN).when().get(LIVE).then().statusCode(200).header(ALLOWED, equalTo(NEW_ORIGIN));
        given().header("Origin", NEW_ORIGIN).header("Access-Control-Request-Method", "POST")
                .when().options("/api/v1/auth/login").then().statusCode(204).header(ALLOWED, equalTo(NEW_ORIGIN));
    }

    @Test
    void thePropertiesWinOverTheTable() throws SQLException {
        assertEquals("http://localhost:5173", config.get(ConfigKeys.CORS_ORIGINS), "default");
        String expiry = config.get("stackflow.jwt.expiry");
        sql("INSERT INTO config (`key`, `value`) VALUES ('stackflow.jwt.expiry', 'PT99H')");
        assertEquals(expiry, config.get("stackflow.jwt.expiry"));
    }
}
