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
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.alert.AlertExamples;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /alert-rules}, {@code /alerts} and {@code /ws/alerts} (I3.2) with a running stream of means. */
@QuarkusTest
class AlertResourceTest {

    private static final String RULES = "/api/v1/alert-rules";
    private static final String ALERTS = "/api/v1/alerts";
    private static final String STREAMS = "/api/v1/streams";
    private static final String PROJECTS = "/api/v1/projects";
    private static final String USERS = "/api/v1/users";

    @TestHTTPResource("/")
    URI server;

    private final HttpClient http = HttpClient.newHttpClient();
    private final List<Integer> users = new ArrayList<>();
    private String owner;
    private String member;
    private int project;
    private int stream;

    @BeforeEach
    void startAStream() {
        owner = login("alert-owner");
        member = login("alert-member");
        project = as(owner).body("{\"name\":\"alerts\"}").when().post(PROJECTS).then().statusCode(201).extract().path("id");
        as(owner).body("{\"userId\":" + users.get(1) + "}").when().post(PROJECTS + "/" + project + "/members").then()
                .statusCode(201);
        as(owner).body("{\"steps\":[{\"kind\":\"RPN\",\"operation\":\"mean\"}]}").when()
                .put(PROJECTS + "/" + project + "/pipeline").then().statusCode(200);
        stream = as(owner).body("{\"name\":\"ticks\",\"sourceType\":\"REST\",\"window\":{\"type\":\"TUMBLING\","
                + "\"unit\":\"COUNT\",\"size\":1},\"projectId\":" + project + "}").when().post(STREAMS).then()
                .statusCode(201).extract().path("id");
        as(owner).when().post(STREAMS + "/" + stream + "/start").then().statusCode(200);
    }

    @AfterEach
    void deleteThem() {
        as(owner).when().delete(PROJECTS + "/" + project).then().statusCode(204);
        users.forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
    }

    private String login(String name) {
        String login = "{\"username\":\"" + name + "\",\"password\":\"Alert-Test-2026\"";
        users.add(TestAuth.given().contentType(ContentType.JSON).body(login + ",\"email\":\"" + name
                + "@merlab.local\",\"roles\":[\"ANALYST\"]}").when().post(USERS).then().statusCode(201)
                .extract().path("id"));
        return RestAssured.given().contentType(ContentType.JSON).body(login + "}").when().post("/api/v1/auth/login")
                .then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private int rule(String token, String condition, double threshold, int cooldown) {
        return as(token).body("{\"name\":\"" + condition + "\",\"streamId\":" + stream + ",\"metric\":\"output\","
                + "\"condition\":\"" + condition + "\",\"threshold\":" + threshold + ",\"severity\":\"INFO\","
                + "\"cooldownSeconds\":" + cooldown + "}").when().post(RULES).then().statusCode(201)
                .body("enabled", equalTo(true)).extract().path("id");
    }

    /** One window for each value; waits until all are calculated. */
    private void send(double... values) throws Exception {
        int before = as(owner).when().get(STREAMS + "/" + stream + "/results").path("total");
        for (double value : values) {
            as(owner).body("{\"points\":[{\"values\":[" + value + "]}]}").when().post(STREAMS + "/" + stream + "/events")
                    .then().statusCode(202);
        }
        for (int i = 0; i < 400; i++) {
            int total = as(owner).when().get(STREAMS + "/" + stream + "/results").path("total");
            if (total == before + values.length) {
                return;
            }
            Thread.sleep(25);
        }
        throw new AssertionError("the windows take too long");
    }

    private JobSocketClient listen(String token, String query) {
        return JobSocketClient.connect(http, server.resolve("/stackflow/ws/alerts" + query).toString(),
                "Authorization", "Bearer " + token);
    }

    private static JsonNode read(JobSocketClient client) throws Exception {
        return new ObjectMapper().readTree(client.nextText());
    }

    @Test
    void aRuleRaisesAnAlertAndSomebodyAcknowledgesIt() throws Exception {
        int rule = rule(owner, "GT", 10, 3600);
        JobSocketClient mine = listen(owner, "?after=0");
        JobSocketClient others = listen(member, "?after=0");
        send(9, 10, 11, 12);
        JsonNode alert = read(mine);
        assertEquals(List.of("11.0", "2", "output 11.0 > 10.0", "OPEN", String.valueOf(rule)), List.of(
                alert.get("value").asText(), alert.get("windowIndex").asText(), alert.get("message").asText(),
                alert.get("state").asText(), alert.get("ruleId").asText()));
        as(owner).when().get(ALERTS + "?state=OPEN").then().statusCode(200).body("total", equalTo(1),
                "items[0].acknowledgedBy", nullValue());
        assertFalse(mine.hasMessages(), "the rule rests for an hour");

        String ack = ALERTS + "/" + alert.get("id").asText() + "/ack";
        as(member).when().put(ack).then().statusCode(404);
        String at = RestAssured.given().header("Authorization", "Bearer " + owner).when().put(ack).then().statusCode(200)
                .body("state", equalTo("ACKNOWLEDGED"), "acknowledgedBy", equalTo(users.get(0)))
                .body("acknowledgedAt", notNullValue()).extract().path("acknowledgedAt");
        as(owner).when().put(ack).then().statusCode(200).body("acknowledgedAt", equalTo(at));
        as(owner).when().get(ALERTS + "?state=OPEN").then().statusCode(200).body("total", equalTo(0));
        as(owner).when().get(ALERTS + "?from=2100-01-01T00:00:00Z").then().statusCode(200).body("items", hasSize(0));
        as(member).when().get(ALERTS).then().statusCode(200).body("total", equalTo(0));
        assertFalse(others.hasMessages());
    }

    @Test
    void aChangeBetweenTwoWindowsIsSeenEveryTime() throws Exception {
        rule(member, "RATE", 2, 0);
        send(1, 2, 5, 5, 1);
        as(member).when().get(ALERTS).then().statusCode(200).body("total", equalTo(2),
                "items.windowIndex", equalTo(List.of(4, 2)), "items[0].message", equalTo("output changed by 4.0 > 2.0"));
        JobSocketClient all = listen(member, "?after=0");
        assertEquals(2, read(all).get("windowIndex").asInt());
        assertEquals(4, read(all).get("windowIndex").asInt());
    }

    @Test
    void aCrossingRaisesOneAlertInEachDirection() throws Exception {
        rule(owner, "CROSS_UP", 0, 0);
        rule(owner, "CROSS_DOWN", 0, 0);
        send(1, 2, -1, -2, 3, 4);
        as(owner).when().get(ALERTS).then().statusCode(200).body("items.windowIndex", equalTo(List.of(4, 2)),
                "items.condition", equalTo(List.of("CROSS_UP", "CROSS_DOWN")),
                "items[0].message", equalTo("output 3.0 crosses 0.0 upwards"));
    }

    @Test
    void whoLeavesTheProjectGetsNoMoreAlerts() throws Exception {
        rule(member, "GT", 0, 0);
        as(owner).when().delete(PROJECTS + "/" + project + "/members/" + users.get(1)).then().statusCode(204);
        send(1);
        as(member).when().get(ALERTS).then().statusCode(200).body("total", equalTo(0));
    }

    @Test
    void theRulesAreChangedAndDeleted() throws Exception {
        String rule = RULES + "/" + rule(owner, "GT", 0, 0);
        as(owner).body(AlertExamples.UPDATE.replace("\"streamId\":3", "\"streamId\":" + stream)
                .replace("\"enabled\":true", "\"enabled\":false")).when().put(rule).then().statusCode(200)
                .body("condition", equalTo("LT"), "severity", equalTo("CRITICAL"), "enabled", equalTo(false));
        as(owner).when().get(RULES).then().statusCode(200).body("$", hasSize(1));
        as(member).when().get(rule).then().statusCode(404);
        send(1);
        as(owner).when().get(ALERTS).then().statusCode(200).body("total", equalTo(0));
        as(owner).when().delete(rule).then().statusCode(204);
        as(owner).when().get(rule).then().statusCode(404);

        as(owner).body(AlertExamples.CREATE.replace("\"streamId\":3", "\"streamId\":999999")).when().post(RULES).then()
                .statusCode(400).body("details[0].field", equalTo("streamId"));
        as(owner).body(AlertExamples.CREATE.replace("\"streamId\":3,", "")).when().post(RULES).then()
                .statusCode(403);
        as(owner).when().get(ALERTS + "?from=yesterday").then().statusCode(400).body("details[0].field", equalTo("from"));
        as(owner).when().get(ALERTS + "?state=NEW").then().statusCode(400);
    }

    private int created(String path, String body) {
        return as(owner).body(body).when().post("/api/v1" + path).then().statusCode(201).extract().path("id");
    }

    private void waitFor(String job) throws Exception {
        for (int i = 0; i < 400; i++) {
            String status = as(owner).when().get("/api/v1/jobs/" + job).then().statusCode(200)
                    .body("correlationId", startsWith("alert-")).extract().path("status");
            if ("COMPLETED".equals(status)) {
                return;
            }
            Thread.sleep(25);
        }
        throw new AssertionError("the job did not end well");
    }

    @Test
    void anAlertSaysSellAndRunsAScenarioAndAUseCase() throws Exception {
        int scenario = created("/scenarios", "{\"name\":\"check\",\"projectId\":" + project
                + ",\"stackSnapshot\":[{\"type\":\"SIGNAL\",\"value\":[1.1,1.2,1.3]}]}");
        int useCase = created("/usecases", "{\"name\":\"check\",\"steps\":[{\"name\":\"mean\",\"kind\":\"SCENARIO\","
                + "\"id\":" + scenario + "}],\"output\":\"mean\"}");
        String body = AlertExamples.CREATE_ACTIONS.replace("\"streamId\":3", "\"streamId\":" + stream)
                .replace("\"scenarioId\":12", "\"scenarioId\":" + scenario)
                .replace("\"useCaseId\":5", "\"useCaseId\":" + useCase);
        as(owner).body(body.replace("\"scenarioId\":" + scenario, "\"scenarioId\":999999")).when().post(RULES).then()
                .statusCode(400).body("details[0].field", equalTo("scenarioId"));
        as(owner).body(body.replace("\"useCaseId\":" + useCase, "\"useCaseId\":999999")).when().post(RULES).then()
                .statusCode(400).body("details[0].field", equalTo("useCaseId"));
        as(owner).body(body.replace("SELL", "ORDER")).when().post(RULES).then().statusCode(400);
        String rule = RULES + "/" + as(owner).body(body).when().post(RULES).then().statusCode(201)
                .body("signal", equalTo("SELL"), "scenarioId", equalTo(scenario), "useCaseId", equalTo(useCase))
                .extract().path("id");

        JobSocketClient mine = listen(owner, "?after=0");
        send(1, 2);
        JsonNode alert = read(mine);
        assertEquals("SELL", alert.get("signal").asText());
        assertFalse(alert.has("actionError"), alert.toString());
        waitFor(alert.get("scenarioJobId").asText());
        waitFor(alert.get("useCaseJobId").asText());
        as(owner).when().put(ALERTS + "/" + alert.get("id").asText() + "/ack").then().statusCode(200)
                .body("scenarioJobId", equalTo(alert.get("scenarioJobId").asText()));

        as(owner).when().delete("/api/v1/usecases/" + useCase).then().statusCode(204);
        as(owner).when().get(rule).then().statusCode(200).body("useCaseId", nullValue(), "signal", equalTo("SELL"));
        List<Integer> signals = as(owner).when().get("/api/v1/signals?limit=50").then().extract().path("items.id");
        signals.forEach(id -> as(owner).when().delete("/api/v1/signals/" + id));
    }

    @Test
    void theAlertTellsWhyItCouldNotRunTheScenario() throws Exception {
        int scenario = created("/scenarios", "{\"name\":\"draft without a project\"}");
        created("/alert-rules", AlertExamples.CREATE.replace("\"streamId\":3", "\"streamId\":" + stream)
                .replace("\"severity\"", "\"scenarioId\":" + scenario + ",\"severity\""));
        JobSocketClient mine = listen(owner, "?after=0");
        send(2);
        JsonNode alert = read(mine);
        assertFalse(alert.has("scenarioJobId"));
        assertTrue(alert.get("actionError").asText().startsWith("Scenario " + scenario + ": "), alert.toString());
        as(owner).when().get(STREAMS + "/" + stream).then().statusCode(200).body("state", equalTo("RUNNING"));
    }
}
