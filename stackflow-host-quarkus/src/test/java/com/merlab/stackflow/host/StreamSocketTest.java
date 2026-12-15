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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /ws/streams/{id}/ingest} and {@code /results} (I2.2) with real connections. */
@QuarkusTest
class StreamSocketTest {

    private static final String STREAMS = "/api/v1/streams";
    private static final String PROJECTS = "/api/v1/projects";
    private static final String USERS = "/api/v1/users";

    @TestHTTPResource("/")
    URI server;

    private final HttpClient http = HttpClient.newHttpClient();
    private final List<Integer> users = new ArrayList<>();
    private String owner;
    private String member;
    private String stranger;
    private int project;
    private int stream;

    @BeforeEach
    void startAStream() {
        owner = login("streamws-owner");
        member = login("streamws-member");
        stranger = login("streamws-stranger");
        project = as(owner).body("{\"name\":\"streamws\"}").when()
                .post(PROJECTS).then().statusCode(201).extract().path("id");
        as(owner).body("{\"userId\":" + users.get(1) + "}").when().post(PROJECTS + "/" + project + "/members").then()
                .statusCode(201);
        as(owner).body("{\"steps\":[{\"kind\":\"RPN\",\"operation\":\"mean\"}]}").when()
                .put(PROJECTS + "/" + project + "/pipeline").then().statusCode(200);
        stream = as(owner).body("{\"name\":\"ticks\",\"sourceType\":\"WEBSOCKET\",\"window\":{\"type\":\"TUMBLING\","
                + "\"unit\":\"COUNT\",\"size\":2},\"projectId\":" + project + "}").when().post(STREAMS).then()
                .statusCode(201).extract().path("id");
        as(owner).when().post(STREAMS + "/" + stream + "/start").then().statusCode(200);
    }

    @AfterEach
    void deleteThem() {
        as(owner).when().delete(PROJECTS + "/" + project).then().statusCode(204);
        users.forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
    }

    private String login(String name) {
        String login = "{\"username\":\"" + name + "\",\"password\":\"Stream-Test-2026\"";
        users.add(TestAuth.given().contentType(ContentType.JSON).body(login + ",\"email\":\"" + name
                + "@merlab.local\",\"roles\":[\"ANALYST\"]}").when().post(USERS).then().statusCode(201)
                .extract().path("id"));
        return RestAssured.given().contentType(ContentType.JSON).body(login + "}").when().post("/api/v1/auth/login")
                .then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private JobSocketClient open(String token, String path) {
        return JobSocketClient.connect(http, server.resolve("/stackflow/ws/streams/" + path).toString(),
                "Authorization", "Bearer " + token);
    }

    private static JsonNode read(JobSocketClient client) throws Exception {
        return new ObjectMapper().readTree(client.nextText());
    }

    private static String points(double... values) {
        List<String> points = new ArrayList<>();
        for (double value : values) {
            points.add("{\"values\":[" + value + "]}");
        }
        return "{\"points\":[" + String.join(",", points) + "]}";
    }

    /** The mean in the next message; also checks the number of the window. */
    private static double mean(JobSocketClient client, int window) throws Exception {
        JsonNode result = read(client);
        assertEquals(window, result.get("windowIndex").asInt(), result.toString());
        return result.get("outputs").get(0).get("value").asDouble();
    }

    @Test
    void pointsGoInAndResultsComeOut() throws Exception {
        JobSocketClient ingest = open(owner, stream + "/ingest");
        ingest.send(points(1, 3));
        JobSocketClient all = open(member, stream + "/results?after=-1");
        assertEquals(2, mean(all, 0));
        for (int i = 0; i < 50; i++) {
            ingest.send(points(i, i));
        }
        for (int i = 0; i < 50; i++) {
            assertEquals(i, mean(all, i + 1));
        }
        JobSocketClient late = open(owner, stream + "/results?after=49");
        assertEquals(49, mean(late, 50));
        JobSocketClient news = open(owner, stream + "/results");
        Thread.sleep(500);
        ingest.send(points(7, 9));
        assertEquals(8, mean(news, 51), "only what comes after the connection");
        assertEquals(8, mean(late, 51));
        assertFalse(ingest.hasMessages(), "nothing to say while all is well");
    }

    @Test
    void aWrongMessageIsExplainedAndTheConnectionStays() throws Exception {
        JobSocketClient ingest = open(owner, stream + "/ingest");
        ingest.send("hello");
        assertEquals("Request body does not match the expected JSON", read(ingest).get("message").asText());
        ingest.send("null");
        assertEquals(400, read(ingest).get("status").asInt());
        ingest.send("{\"points\":[]}");
        assertEquals("points", read(ingest).get("details").get(0).get("field").asText());
        as(owner).when().post(STREAMS + "/" + stream + "/stop").then().statusCode(200);
        ingest.send(points(1, 2));
        assertEquals(409, read(ingest).get("status").asInt());
        as(owner).when().post(STREAMS + "/" + stream + "/start").then().statusCode(200);
        JobSocketClient results = open(owner, stream + "/results?after=-1");
        ingest.send(points(4, 6));
        assertEquals(5, mean(results, 0));
    }

    @Test
    void aMessageMayHaveTenThousandPoints() throws Exception {
        JobSocketClient results = open(owner, stream + "/results?after=-1");
        double[] many = new double[10_000];
        Arrays.fill(many, 1.084123456789);
        String text = points(many);
        assertTrue(text.length() > 65_536);
        open(owner, stream + "/ingest").send(text);
        for (int i = 0; i < 100; i++) { // enough; the others come the same way
            assertEquals(1.084123456789, mean(results, i), 1e-12);
        }
    }

    @Test
    void onlyWhoMayGetsIn() throws Exception {
        assertEquals("1008 Stream not found: " + stream, open(stranger, stream + "/ingest").closed());
        assertEquals("1008 Stream not found: " + stream, open(stranger, stream + "/results").closed());
        assertEquals("1008 Stream not found: abc", open(owner, "abc/ingest").closed());
        assertTrue(open(member, stream + "/ingest").closed().startsWith("1008 Only its creator"));
        assertEquals("1008 after must be a whole number from -1 on", open(owner, stream + "/results?after=x").closed());
    }
}
