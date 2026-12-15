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
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;

import com.merlab.stackflow.contract.stream.StreamExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /streams} over HTTP (I1.4) with the examples of Swagger and the pipeline of the trading example. */
@QuarkusTest
class StreamResourceTest {

    private static final String STREAMS = "/api/v1/streams";
    private static final String PROJECTS = "/api/v1/projects";
    private static final String USERS = "/api/v1/users";

    private final List<Integer> users = new ArrayList<>();
    private String owner;
    private String stranger;
    private int project;

    @BeforeEach
    void createUsersAndAProject() throws Exception {
        owner = login("stream-http", "ANALYST");
        stranger = login("stream-stranger", "ANALYST");
        project = as(owner).body("{\"name\":\"stream-http\"}").when().post(PROJECTS).then().statusCode(201)
                .extract().path("id");
        as(owner).body(Files.readString(Path.of("../docs/v2/examples/trading-ma-ml.json"))).when()
                .put(PROJECTS + "/" + project + "/pipeline").then().statusCode(200);
    }

    @AfterEach
    void deleteThem() {
        as(owner).when().delete(PROJECTS + "/" + project).then().statusCode(204);
        users.forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
    }

    private String login(String name, String role) {
        String login = "{\"username\":\"" + name + "\",\"password\":\"Stream-Test-2026\"";
        users.add(TestAuth.given().contentType(ContentType.JSON).body(login + ",\"email\":\"" + name
                + "@merlab.local\",\"roles\":[\"" + role + "\"]}").when().post(USERS).then().statusCode(201)
                .extract().path("id"));
        return io.restassured.RestAssured.given().contentType(ContentType.JSON).body(login + "}").when()
                .post("/api/v1/auth/login").then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return io.restassured.RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private String mine(String example) {
        return example.replace("\"projectId\":4", "\"projectId\":" + project);
    }

    private String create(String example) {
        int id = as(owner).body(mine(example)).when().post(STREAMS).then().statusCode(201)
                .body("state", equalTo("CREATED"), "pipelineVersion", equalTo(1), "droppedPoints", equalTo(0))
                .extract().path("id");
        return STREAMS + "/" + id;
    }

    private static ValidatableResponse post(String token, String path) {
        return io.restassured.RestAssured.given().header("Authorization", "Bearer " + token).when().post(path).then();
    }

    @Test
    void theExamplesRunFromCreateToDelete() throws Exception {
        String stream = create(StreamExamples.CREATE);
        as(owner).when().get(stream).then().statusCode(200).body("window.slide", equalTo(1), "config.horizon", equalTo(5),
                "error", nullValue());
        as(owner).when().get(STREAMS).then().statusCode(200).body("items", hasSize(1), "total", equalTo(1));
        post(owner, stream + "/stop").statusCode(409).body("message", containsString("is not running"));
        post(owner, stream + "/start").statusCode(200).body("state", equalTo("RUNNING"));
        post(owner, stream + "/start").statusCode(409).body("message", containsString("already running"));
        as(owner).body(mine(StreamExamples.UPDATE)).when().put(stream).then().statusCode(409);
        as(owner).when().delete(stream).then().statusCode(409);

        as(owner).body(prices(61)).when().post(stream + "/events").then().statusCode(202);
        for (int i = 0; i < 200 && as(owner).when().get(stream + "/results").<Integer>path("total") < 2; i++) {
            Thread.sleep(50);
        }
        as(owner).when().get(stream + "/results?limit=1").then().statusCode(200).body("total", equalTo(2),
                "items", hasSize(1), "items[0].windowIndex", equalTo(1), "items[0].windowEnd", equalTo(61),
                "items[0].outputs[0].value", hasSize(5), "items[0].error", nullValue());

        post(owner, stream + "/stop").statusCode(200).body("state", equalTo("STOPPED"));
        as(owner).body(mine(StreamExamples.UPDATE)).when().put(stream).then().statusCode(200)
                .body("window.size", equalTo(120), "retentionDays", equalTo(30), "state", equalTo("STOPPED"));
        as(owner).when().delete(stream).then().statusCode(204);
        as(owner).when().get(stream).then().statusCode(404);
    }

    private static String prices(int count) {
        return "{\"points\":[" + IntStream.range(0, count).mapToObj(i -> "{\"values\":["
                + (1.08 + Math.sin(i) / 1000) + "]}")
                .collect(Collectors.joining(",")) + "]}";
    }

    @Test
    void onlyARunningStreamOfThisSourceTakesPoints() {
        String stream = create(StreamExamples.CREATE_TIME);
        as(owner).body(StreamExamples.EVENTS_TIME).when().post(stream + "/events").then().statusCode(409)
                .body("message", containsString("start it first"));
        post(owner, stream + "/start").statusCode(200);
        as(owner).body(StreamExamples.EVENTS_TIME).when().post(stream + "/events").then().statusCode(202);
        as(owner).body(StreamExamples.EVENTS).when().post(stream + "/events").then().statusCode(400)
                .body("details[0].field", equalTo("points[0].timestamp"));
        as(owner).body("{\"points\":[]}").when().post(stream + "/events").then().statusCode(400);
        as(owner).body("{\"points\":[{\"values\":[null]}]}").when().post(stream + "/events").then().statusCode(400);
        as(stranger).body(StreamExamples.EVENTS_TIME).when().post(stream + "/events").then().statusCode(404);

        String other = create(StreamExamples.CREATE.replace("REST", "WEBSOCKET"));
        post(owner, other + "/start").statusCode(200);
        as(owner).body(StreamExamples.EVENTS).when().post(other + "/events").then().statusCode(409)
                .body("message", containsString("takes its points from WEBSOCKET, not from REST"));
    }

    @Test
    void anApiKeyMaySendPoints() {
        String stream = create(StreamExamples.CREATE);
        post(owner, stream + "/start").statusCode(200);
        String key = as(owner).body("{\"name\":\"feed\"}").when().post("/api/v1/api-keys").then().statusCode(201)
                .extract().path("secret");
        io.restassured.RestAssured.given().header("X-API-Key", key).contentType(ContentType.JSON).body(StreamExamples.EVENTS)
                .when().post(stream + "/events").then().statusCode(202);
    }

    @Test
    void aTumblingWindowHasNoSlide() {
        as(owner).when().get(create(StreamExamples.CREATE_TIME)).then().statusCode(200)
                .body("window.type", equalTo("TUMBLING"), "window.slide", nullValue(), "retentionDays", equalTo(7));
    }

    @Test
    void othersDoNotSeeItAndAnAdminDoes() {
        String stream = create(StreamExamples.CREATE);
        as(stranger).when().get(stream).then().statusCode(404);
        as(stranger).when().get(stream + "/results").then().statusCode(404);
        post(stranger, stream + "/start").statusCode(404);
        as(stranger).body(mine(StreamExamples.CREATE)).when().post(STREAMS).then().statusCode(404);
        TestAuth.given().when().get(stream).then().statusCode(200);
        io.restassured.RestAssured.given().when().get(stream).then().statusCode(401);
    }

    @Test
    void aWrongBodyIsExplained() {
        as(owner).body("{\"name\":\"x\",\"sourceType\":\"KAFKA\",\"window\":{\"type\":\"SLIDING\",\"unit\":\"COUNT\","
                + "\"size\":5}}").when().post(STREAMS).then().statusCode(400)
                .body("details.field", hasItems("sourceType", "slide", "projectId"));
        as(owner).body(mine(StreamExamples.CREATE).replace("\"retentionDays\"", "\"pipelineVersion\":9,\"retentionDays\""))
                .when().post(STREAMS).then().statusCode(400).body("details[0].field", equalTo("pipelineVersion"));
        String noWindow = create(StreamExamples.CREATE.replace("{\"window\":5,", "{"));
        post(owner, noWindow + "/start").statusCode(409).body("details[0].field", equalTo("config.window"));
    }
}
