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
import static org.hamcrest.Matchers.nullValue;

import com.merlab.stackflow.contract.pipeline.PipelineExamples;
import com.merlab.stackflow.contract.project.ProjectExamples;
import com.merlab.stackflow.contract.scenario.ScenarioExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /scenarios} (GSM5.4) in the running application, with the owner and a member of a project, and an ADMIN. */
@QuarkusTest
class ScenarioResourceTest {

    private static final String PROJECTS = "/api/v1/projects";
    private static final String USERS = "/api/v1/users";
    private static final String SCENARIOS = "/api/v1/scenarios";
    private static final String FILES = "/api/v1/files";
    private static final String PASSWORD = "Scenario-Test-2026";

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String member;
    private String admin;
    private int project;

    @BeforeEach
    void createUsersAndAProject() {
        owner = login("scenario-owner", "ANALYST");
        member = login("scenario-member", "ANALYST");
        admin = login("scenario-admin", "ADMIN");
        project = as(owner).body(ProjectExamples.CREATE).when().post(PROJECTS).then().statusCode(201)
                .extract().path("id");
        as(owner).body("{\"userId\":" + users.get("scenario-member") + "}").when()
                .post(PROJECTS + "/" + project + "/members").then().statusCode(201);
        as(owner).body(PipelineExamples.SAVE_VOICE).when().put(PROJECTS + "/" + project + "/pipeline").then()
                .statusCode(200);
    }

    @AfterEach
    void deleteEverything() {
        as(admin).when().delete(PROJECTS + "/" + project); // its scenarios become drafts and go with their users
        users.values().forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
    }

    private String login(String name, String role) {
        users.put(name, TestAuth.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"email\":\"" + name + "@merlab.local\",\"password\":\"" + PASSWORD
                        + "\",\"roles\":[\"" + role + "\"]}")
                .when().post(USERS).then().statusCode(201).extract().path("id"));
        return RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post("/api/v1/auth/login").then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private static String file(String token) {
        return "file:" + RestAssured.given().header("Authorization", "Bearer " + token)
                .multiPart("file", "note.txt", "voice".getBytes(StandardCharsets.UTF_8), "text/plain").when().post(FILES)
                .then().statusCode(201).extract().path("id");
    }

    private static int create(String token, String body) {
        return as(token).body(body).when().post(SCENARIOS).then().statusCode(201).extract().path("id");
    }

    private String forProject(String example) {
        return example.replace("\"projectId\":4", "\"projectId\":" + project);
    }

    @Test
    void aDraftBecomesReady() {
        int id = as(owner).body(ScenarioExamples.CREATE_DRAFT).when().post(SCENARIOS).then().statusCode(201)
                .body("status", equalTo("DRAFT")).body("missing", contains("projectId")).body("golden", equalTo(false))
                .body("data.size()", equalTo(0)).body("$", not(hasKey("projectId")))
                .body("createdBy", equalTo(users.get("scenario-owner"))).extract().path("id");
        as(owner).body(forProject(ScenarioExamples.UPDATE)).when().put(SCENARIOS + "/" + id).then().statusCode(200)
                .body("status", equalTo("READY")).body("missing.size()", equalTo(0)).body("pipelineVersion", equalTo(1))
                .body("config.cutoff", equalTo(0.3f)).body("stackSnapshot[0].meta.sampleRate", equalTo(8000))
                .body("stackSnapshot[0].value[1]", equalTo(0.7f));
        as(member).when().get(SCENARIOS + "?limit=5").then().statusCode(200).body("total", equalTo(1))
                .body("items.id", contains(id)).body("items.status", contains("READY"));
        as(member).body(forProject(ScenarioExamples.UPDATE)).when().put(SCENARIOS + "/" + id).then().statusCode(403);
        as(member).when().delete(SCENARIOS + "/" + id).then().statusCode(403);
        as(owner).when().delete(SCENARIOS + "/" + id).then().statusCode(204);
        as(owner).when().get(SCENARIOS + "/" + id).then().statusCode(404);
    }

    @Test
    void theDataListAndADeletedFile() {
        int id = create(owner, "{\"name\":\"Files\"}");
        String entities = SCENARIOS + "/" + id + "/entities";
        String first = file(owner);
        String second = file(owner);
        int firstId = as(owner).body(ScenarioExamples.ADD_DATA.replace("signal:12", first)).when().post(entities).then()
                .statusCode(201).body("ref", equalTo(first)).body("role", equalTo("input"))
                .body("available", equalTo(true)).extract().path("id");
        as(owner).body("{\"ref\":\"" + second + "\"}").when().post(entities).then().statusCode(201);
        as(owner).when().get(entities).then().statusCode(200).body("ref", contains(first, second));
        as(owner).when().delete(FILES + "/" + second.substring(5)).then().statusCode(204);
        as(owner).when().get(SCENARIOS + "/" + id).then().statusCode(200).body("data.available", contains(true, false))
                .body("missing", contains("projectId", second));
        as(owner).when().delete(entities + "/" + firstId).then().statusCode(204);
        as(owner).when().delete(entities + "/" + firstId).then().statusCode(404);
        as(owner).when().get(entities).then().body("ref", contains(second));
        as(member).when().get(entities).then().statusCode(404);
        String foreign = file(member);
        for (String ref : List.of("signal:999999999", "signal:9999999999999999999", "model:5", foreign)) {
            as(owner).body("{\"ref\":\"" + ref + "\"}").when().post(entities).then().statusCode(400)
                    .body("details[0].field", equalTo("ref"));
        }
        for (String file : List.of(first, foreign)) {
            as(admin).when().delete(FILES + "/" + file.substring(5)).then().statusCode(204);
        }
    }

    /** P1: the scenario stays, as a draft; a workspace can still open it. */
    @Test
    void aDeletedProjectLeavesADraft() {
        int id = create(member, forProject(ScenarioExamples.UPDATE));
        as(owner).body("{\"name\":\"x\",\"objectType\":\"SCENARIO\",\"objectId\":" + id + "}").when()
                .post("/api/v1/workspaces").then().statusCode(201).body("objectAvailable", equalTo(true));
        as(owner).when().delete(PROJECTS + "/" + project).then().statusCode(204);
        as(member).when().get(SCENARIOS + "/" + id).then().statusCode(200).body("status", equalTo("DRAFT"))
                .body("missing", contains("projectId")).body("pipelineVersion", nullValue());
        as(owner).when().get(SCENARIOS + "/" + id).then().statusCode(404);
        as(owner).when().get("/api/v1/workspaces").then().body("objectAvailable", contains(false));
    }

    /** P2: in a project it stays without a creator, and the owner of the project may change it. */
    @Test
    void aDeletedUserLeavesTheScenarioToTheProject() {
        int id = create(member, forProject(ScenarioExamples.UPDATE));
        int draft = create(member, ScenarioExamples.CREATE_DRAFT);
        TestAuth.given().when().delete(USERS + "/" + users.remove("scenario-member")).then().statusCode(204);
        as(owner).body(forProject(ScenarioExamples.UPDATE)).when().put(SCENARIOS + "/" + id).then().statusCode(200)
                .body("$", not(hasKey("createdBy"))).body("status", equalTo("READY"));
        as(admin).when().get(SCENARIOS + "/" + draft).then().statusCode(404);
        as(owner).when().delete(SCENARIOS + "/" + id).then().statusCode(204);
    }

    /** Two at the same time must not lose each other, nor give 500. */
    @Test
    void dataIsAddedAtTheSameTime() {
        int id = create(owner, "{\"name\":\"Files\"}");
        String file = file(owner);
        IntStream.range(0, 8).parallel().forEach(i -> as(owner).body("{\"ref\":\"" + file + "\"}").when()
                .post(SCENARIOS + "/" + id + "/entities").then().statusCode(201));
        as(owner).when().get(SCENARIOS + "/" + id + "/entities").then().body("size()", equalTo(8));
        as(admin).when().delete(FILES + "/" + file.substring(5)).then().statusCode(204);
    }

    @Test
    void wrongRequestsAreRefused() {
        Map.of("{\"description\":\"x\"}", "name", "{\"name\":\"x\",\"pipelineVersion\":1}", "pipelineVersion",
                "{\"name\":\"x\",\"projectId\":" + project + ",\"pipelineVersion\":9}", "pipelineVersion",
                "{\"name\":\"x\",\"config\":{\"fft\":1}}", "config.fft",
                "{\"name\":\"x\",\"data\":[{\"ref\":\"signal:999999999\"}]}", "data[0].ref",
                "{\"name\":\"x\",\"stackSnapshot\":[{\"type\":\"SCALAR\",\"value\":\"a\"}]}", "stackSnapshot[0].value")
                .forEach((body, field) -> as(owner).body(body).when().post(SCENARIOS).then().statusCode(400)
                        .body("details[0].field", equalTo(field)));
        as(owner).body("{\"name\":\"x\",\"projectId\":999999999}").when().post(SCENARIOS).then().statusCode(404);
        as(owner).when().get(SCENARIOS + "?limit=0").then().statusCode(400);
        as(owner).when().get(SCENARIOS).then().body("total", equalTo(0));
        as(login("scenario-viewer", "VIEWER")).when().get(SCENARIOS).then().statusCode(403);
        RestAssured.given().when().get(SCENARIOS).then().statusCode(401);
    }
}
