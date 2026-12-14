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
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.storage.dao.DbConnectionDao;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.Map;
import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** F4.2 to F4.4: connections to external databases, here the MariaDB of the tests themselves. */
@QuarkusTest
class DbConnectionResourceTest {

    private static final String API = "/api/v1";
    private static final String CONNECTIONS = API + "/db-connections";
    private static final String PASSWORD = "Connection-Test-2026";

    @Inject
    DbConnectionDao dao;

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String stranger;

    @BeforeEach
    void createUsers() {
        owner = login("connection-owner");
        stranger = login("connection-stranger");
    }

    @AfterEach
    void deleteUsers() {
        users.values().forEach(id -> TestAuth.given().when().delete(API + "/users/" + id).then().statusCode(204));
    }

    private String login(String name) {
        users.put(name, TestAuth.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"email\":\"" + name + "@merlab.local\",\"password\":\""
                        + PASSWORD + "\",\"roles\":[\"ANALYST\"]}")
                .when().post(API + "/users").then().statusCode(201).extract().path("id"));
        return RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post(API + "/auth/login").then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private static String config(String key) {
        return ConfigProvider.getConfig().getValue(key, String.class);
    }

    /** The database of the tests, as an external connection; the password is read, never shown. */
    private static String testDatabase(String name, String password) {
        String port = ConfigProvider.getConfig().getOptionalValue("stackflow.db.port", String.class).orElse("3307");
        return "{\"name\":\"" + name + "\",\"type\":\"MARIADB\",\"host\":\"localhost\",\"port\":" + port
                + ",\"database\":\"stackflowdb_test\",\"user\":\"" + config("quarkus.datasource.username") + "\""
                + (password == null ? "" : ",\"password\":\"" + password.replace("\\", "\\\\")
                        .replace("\"", "\\\"") + "\"") + "}";
    }

    @Test
    void thePasswordIsStoredEncryptedAndNeverGivenBack() {
        String secret = config("quarkus.datasource.password");
        int id = as(owner).body(testDatabase("tests", secret)).when().post(CONNECTIONS).then().statusCode(201)
                .body("name", equalTo("tests")).body("type", equalTo("MARIADB")).body("passwordSet", equalTo(true))
                .body("$", not(hasKey("password"))).body("createdAt", not(nullValue())).extract().path("id");
        String stored = dao.findById((long) id).getPasswordEncrypted();
        assertTrue(stored.startsWith("v1:"));
        assertFalse(stored.contains(secret));
        as(owner).when().get(CONNECTIONS).then().statusCode(200).body("id", hasItem(id))
                .body("password", not(hasItem(secret)));
        as(owner).body(testDatabase("tests renamed", null)).when().put(CONNECTIONS + "/" + id).then().statusCode(200)
                .body("name", equalTo("tests renamed")).body("passwordSet", equalTo(true));
        assertTrue(dao.findById((long) id).getPasswordEncrypted().equals(stored), "no password keeps the old one");
        as(stranger).when().get(CONNECTIONS + "/" + id).then().statusCode(404)
                .body("message", equalTo("Database connection not found: " + id));
        as(owner).body(testDatabase("x", "y").replace("localhost", "localhost/other?x=1")).when().post(CONNECTIONS)
                .then().statusCode(400).body("details[0].field", equalTo("host"));
        as(owner).body(testDatabase("x", "y").replace("MARIADB", "ORACLE")).when().post(CONNECTIONS)
                .then().statusCode(400);
        as(owner).when().delete(CONNECTIONS + "/" + id).then().statusCode(204);
        as(owner).when().get(CONNECTIONS + "/" + id).then().statusCode(404);
    }

    @Test
    void aTestSaysWhetherTheDatabaseAnswers() {
        String secret = config("quarkus.datasource.password");
        int good = as(owner).body(testDatabase("tests", secret)).when().post(CONNECTIONS).then().statusCode(201)
                .extract().path("id");
        as(owner).when().post(CONNECTIONS + "/" + good + "/test").then().statusCode(200)
                .body("success", equalTo(true)).body("message", equalTo("connected"))
                .body("serverVersion", startsWith("MariaDB")).body("latencyMs", not(nullValue()));
        String wrong = "not-" + secret + "-wrong";
        int bad = as(owner).body(testDatabase("wrong password", wrong)).when().post(CONNECTIONS).then().statusCode(201)
                .extract().path("id");
        String message = as(owner).when().post(CONNECTIONS + "/" + bad + "/test").then().statusCode(200)
                .body("success", equalTo(false)).body("latencyMs", nullValue()).extract().path("message");
        assertTrue(message.contains("Access denied"), message);
        assertFalse(message.contains(wrong), "never the password");
        int nobody = as(owner).body("{\"name\":\"nobody\",\"type\":\"POSTGRESQL\",\"host\":\"127.0.0.1\","
                + "\"port\":1,\"database\":\"ticks\",\"user\":\"reader\"}").when().post(CONNECTIONS).then()
                .statusCode(201).extract().path("id");
        as(owner).when().post(CONNECTIONS + "/" + nobody + "/test").then().statusCode(200)
                .body("success", equalTo(false)).body("message", containsString("onnection"));
        as(stranger).when().post(CONNECTIONS + "/" + good + "/test").then().statusCode(404);
    }

    private String finished(String job) throws InterruptedException {
        long end = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(20);
        String status;
        while (!java.util.List.of("COMPLETED", "FAILED").contains(status = as(owner).when().get(API + "/jobs/" + job)
                .path("status"))) {
            assertTrue(System.nanoTime() < end, "still " + status);
            Thread.sleep(20);
        }
        return status;
    }

    @Test
    void theRowsOfAQueryBecomeADataset() throws InterruptedException {
        int connection = as(owner).body(testDatabase("tests", config("quarkus.datasource.password")))
                .when().post(CONNECTIONS).then().statusCode(201).extract().path("id");
        String query = "SELECT 1 AS a, 2.5 AS b, TRUE AS c, NULL AS d UNION ALL SELECT 3, 4.5, FALSE, NULL";
        String job = as(owner).body("{\"query\":\"" + query + "\",\"datasetName\":\"two rows\",\"maxRows\":10}")
                .when().post(CONNECTIONS + "/" + connection + "/import").then().statusCode(202)
                .body("type", equalTo("DATA_IMPORT")).extract().path("jobId");
        assertTrue("COMPLETED".equals(finished(job)));
        int dataset = as(owner).when().get(API + "/jobs/" + job + "/result").then().statusCode(200)
                .extract().path("result.id");
        as(owner).when().get(API + "/datasets/" + dataset).then().statusCode(200).body("name", equalTo("two rows"))
                .body("columns", org.hamcrest.Matchers.contains("a", "b", "c", "d")).body("rows", equalTo(2))
                .body("origin", equalTo("DB")).body("format", equalTo("SQL"));
        as(owner).when().get(API + "/datasets/" + dataset + "/data").then().statusCode(200)
                .body("rows[1][0]", equalTo(3.0f)).body("rows[1][1]", equalTo(4.5f)).body("rows[1][2]", equalTo(0.0f));
        String limited = as(owner).body("{\"query\":\"" + query + "\",\"datasetName\":\"one row\",\"maxRows\":1}")
                .when().post(CONNECTIONS + "/" + connection + "/import").then().statusCode(202).extract().path("jobId");
        finished(limited);
        int one = as(owner).when().get(API + "/jobs/" + limited + "/result").then().extract().path("result.id");
        as(owner).when().get(API + "/datasets/" + one).then().body("rows", equalTo(1));
        String text = as(owner).body("{\"query\":\"SELECT 'EURUSD' AS symbol\",\"datasetName\":\"text\"}")
                .when().post(CONNECTIONS + "/" + connection + "/import").then().statusCode(202).extract().path("jobId");
        assertTrue("FAILED".equals(finished(text)));
        as(owner).body("{\"query\":\"DELETE FROM users\",\"datasetName\":\"x\"}")
                .when().post(CONNECTIONS + "/" + connection + "/import").then().statusCode(400);
        as(stranger).body("{\"query\":\"SELECT 1\",\"datasetName\":\"x\"}")
                .when().post(CONNECTIONS + "/" + connection + "/import").then().statusCode(404);
    }

    @Test
    void aConnectionGoesWithItsUser() {
        int id = as(stranger).body(testDatabase("gone", "nothing")).when().post(CONNECTIONS).then().statusCode(201)
                .extract().path("id");
        TestAuth.given().when().delete(API + "/users/" + users.remove("connection-stranger")).then().statusCode(204);
        assertTrue(dao.findById((long) id) == null);
        as(owner).body(testDatabase("x", null)).when().post(CONNECTIONS).then().statusCode(201)
                .body("passwordSet", equalTo(false)).body("user", containsString(""));
    }
}
