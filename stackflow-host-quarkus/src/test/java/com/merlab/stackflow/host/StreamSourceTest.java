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
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.stream.StreamExamples;
import com.merlab.stackflow.domain.config.ConfigKeys;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import jakarta.websocket.Session;
import java.net.URI;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Streams with a source of their own (I4.3): a file, and an exchange that speaks like Kraken. */
@QuarkusTest
class StreamSourceTest {

    private static final String STREAMS = "/api/v1/streams";
    private static final String PROJECTS = "/api/v1/projects";
    private static final String USERS = "/api/v1/users";
    private static final String LOGIN = "{\"username\":\"source-owner\",\"password\":\"Source-Test-2026\"";

    @TestHTTPResource("/test/exchange")
    URI exchange;

    private int user;
    private String token;
    private int project;

    @BeforeEach
    void createAProject() {
        System.setProperty(ConfigKeys.STREAM_KRAKEN_URL, exchange.toString().replaceFirst("http", "ws"));
        FakeExchange.CLIENTS.clear();
        user = TestAuth.given().contentType(ContentType.JSON).body(LOGIN
                + ",\"email\":\"source-owner@merlab.local\",\"roles\":[\"ANALYST\"]}").when().post(USERS).then()
                .statusCode(201).extract().path("id");
        token = RestAssured.given().contentType(ContentType.JSON).body(LOGIN + "}").when().post("/api/v1/auth/login")
                .then().statusCode(200).extract().path("token");
        project = me().body("{\"name\":\"sources\"}").when().post(PROJECTS).then().statusCode(201).extract().path("id");
        me().body("{\"steps\":[{\"kind\":\"RPN\",\"operation\":\"mean\"}]}").when()
                .put(PROJECTS + "/" + project + "/pipeline").then().statusCode(200);
    }

    @AfterEach
    void deleteThem() {
        System.clearProperty(ConfigKeys.STREAM_KRAKEN_URL);
        me().when().delete(PROJECTS + "/" + project).then().statusCode(204);
        TestAuth.given().when().delete(USERS + "/" + user).then().statusCode(204);
    }

    private RequestSpecification me() {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private ValidatableResponse create(String type, String window, String source) {
        return me().body("{\"name\":\"live\",\"sourceType\":\"" + type + "\",\"window\":{\"type\":\"TUMBLING\"," + window
                + "},\"projectId\":" + project + ",\"source\":" + source + "}").when().post(STREAMS).then();
    }

    private String started(String type, String window, String source) {
        int id = create(type, window, source).statusCode(201).extract().path("id");
        me().when().post(STREAMS + "/" + id + "/start").then().statusCode(200).body("error", nullValue());
        return STREAMS + "/" + id;
    }

    private void waitFor(String what, BooleanSupplier condition) throws InterruptedException {
        for (int i = 0; i < 400; i++) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(25);
        }
        throw new AssertionError(what);
    }

    private <T> T value(String path, String field) {
        return me().when().get(path).then().statusCode(200).extract().path(field);
    }

    private static Session client(int number) {
        return FakeExchange.CLIENTS.stream().skip(number).findFirst().orElse(null);
    }

    @Test
    void aFileIsPlayedToItsEnd() throws Exception {
        StringBuilder text = new StringBuilder("time,close\n");
        for (int hour = 0; hour < 10; hour++) {
            text.append("2026-11-02T0").append(hour).append(":00:00Z,").append(hour).append('\n');
        }
        String file = RestAssured.given().header("Authorization", "Bearer " + token)
                .multiPart("file", "prices.csv", text.toString().getBytes(), "text/csv").when().post("/api/v1/files").then()
                .statusCode(201).extract().path("id");
        String hours = "\"unit\":\"MILLISECONDS\",\"size\":7200000";
        String stream = started("FILE", hours,
                "{\"fileId\":\"" + file + "\",\"values\":[\"close\"],\"timeColumn\":\"time\",\"speed\":360000}");
        waitFor("the file has no end", () -> "STOPPED".equals(value(stream, "state")));
        me().when().get(stream + "/results").then().statusCode(200).body("total", equalTo(4),
                "items[0].outputs[0].value", equalTo(6.5f), "items[3].outputs[0].value", equalTo(0.5f));

        create("FILE", hours, "{\"fileId\":\"" + file + "\",\"values\":[\"close\"]}").statusCode(400)
                .body("details[0].field", equalTo("source.timeColumn"));
        me().when().delete("/api/v1/files/" + file).then().statusCode(204);
        me().when().post(stream + "/start").then().statusCode(400).body("details[0].field", equalTo("source.fileId"));
        me().when().get(stream).then().body("state", equalTo("STOPPED"), "source.speed", equalTo(360000));
    }

    @Test
    void theConnectionToAnExchangeComesBack() throws Exception {
        String stream = started("KRAKEN", "\"unit\":\"COUNT\",\"size\":2", "{\"symbol\":\"EUR/USD\"}");
        waitFor("nobody has connected", () -> client(0) != null);
        FakeExchange.price(client(0), 1, 3, 1);
        FakeExchange.price(client(0), 1, 3, 2); // only the amount is new
        FakeExchange.price(client(0), 3, 5, 3);
        waitFor("no result", () -> this.<Integer>value(stream + "/results", "total") == 1);
        me().when().post(stream + "/events").then().statusCode(400);
        client(0).close();
        waitFor("no problem", () -> value(stream, "error") != null);
        me().when().get(stream).then().body("state", equalTo("RUNNING"), "error", containsString("No connection to Kraken"));
        waitFor("no second connection", () -> client(1) != null);
        FakeExchange.price(client(1), 5, 7, 4);
        FakeExchange.price(client(1), 7, 9, 5);
        waitFor("no second result", () -> this.<Integer>value(stream + "/results", "total") == 2);
        me().when().get(stream + "/results").then().body("items.outputs.value.flatten()", equalTo(List.of(7f, 3f)));
        me().when().get(stream).then().body("error", nullValue());
        me().when().post(stream + "/stop").then().statusCode(200);
        waitFor("still connected", () -> !client(1).isOpen());
        assertEquals(2, FakeExchange.CLIENTS.size());
    }

    @Test
    void anUnknownSymbolEndsTheStream() throws Exception {
        String stream = started("KRAKEN", "\"unit\":\"COUNT\",\"size\":2", "{\"symbol\":\"foo/bar\"}");
        waitFor("it still runs", () -> "FAILED".equals(value(stream, "state")));
        me().when().get(stream).then().body("error", equalTo("Kraken: Currency pair not supported FOO/BAR"));
    }

    @Test
    void theExamplesFitAndWrongSettingsAreNamed() {
        for (String example : List.of(StreamExamples.CREATE_KRAKEN, StreamExamples.CREATE_BINANCE)) {
            me().body(example.replace("\"projectId\":4", "\"projectId\":" + project)).when().post(STREAMS).then()
                    .statusCode(201);
        }
        assertTrue(StreamExamples.CREATE_FILE.contains("\"sourceType\":\"FILE\""));
        String two = "\"unit\":\"COUNT\",\"size\":2";
        create("REST", two, "{\"symbol\":\"EUR/USD\"}").statusCode(400).body("details[0].field", equalTo("source"));
        create("KRAKEN", two, "{}").statusCode(400).body("details[0].field", equalTo("source.symbol"));
        create("FILE", two, "{\"fileId\":999999,\"values\":[\"close\"]}").statusCode(400)
                .body("details[0].field", equalTo("source.fileId"));
        create("COINBASE", two, "{}").statusCode(400).body("details[0].field", equalTo("sourceType"));
    }
}
