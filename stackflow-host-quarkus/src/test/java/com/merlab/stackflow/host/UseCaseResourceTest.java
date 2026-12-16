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
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;

import com.merlab.stackflow.contract.project.ProjectExamples;
import com.merlab.stackflow.contract.usecase.UseCaseExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /usecases} (GSM8.3, steps GSM10.3) in the running application, with an owner, a member and an ADMIN. */
@QuarkusTest
class UseCaseResourceTest {

    private static final String PROJECTS = "/api/v1/projects";
    private static final String SCENARIOS = "/api/v1/scenarios";
    private static final String USE_CASES = "/api/v1/usecases";
    private static final String USERS = "/api/v1/users";
    private static final String PASSWORD = "Use-Case-Test-2026";

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String member;
    private String admin;
    private int project;
    private int scenario;

    @BeforeEach
    void createUsersAProjectAndAScenario() {
        owner = login("usecase-owner", "ANALYST");
        member = login("usecase-member", "ANALYST");
        admin = login("usecase-admin", "ADMIN");
        project = created(owner, PROJECTS, ProjectExamples.CREATE);
        scenario = created(owner, SCENARIOS, "{\"name\":\"calm\"}");
    }

    /** The use cases go with their users. */
    @AfterEach
    void deleteEverything() {
        as(admin).when().delete(PROJECTS + "/" + project);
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

    private static int created(String token, String path, String body) {
        return as(token).body(body).when().post(path).then().statusCode(201).extract().path("id");
    }

    private String withIds(String example) {
        return example.replaceAll("\"id\":4\\b", "\"id\":" + project).replaceAll("\"id\":[67]\\b", "\"id\":" + scenario);
    }

    @Test
    void theExamplesAreStoredChangedAndDeleted() {
        int idea = created(owner, USE_CASES, UseCaseExamples.CREATE_IDEA);
        int markets = created(owner, USE_CASES, withIds(UseCaseExamples.CREATE));
        as(owner).when().get(USE_CASES).then().statusCode(200).body("id", contains(idea, markets))
                .body("[0].references", hasSize(0)).body("[0].operations[0].params.seconds", equalTo(10))
                .body("[1].references.id", contains(project, scenario))
                .body("[1].references.available", contains(true, true))
                .body("[1].references.role", contains("indicators", "calm market"))
                .body("[1].createdBy", equalTo(users.get("usecase-owner")));
        String path = USE_CASES + "/" + markets;
        as(owner).body(withIds(UseCaseExamples.UPDATE)).when().put(path).then().statusCode(200)
                .body("references", hasSize(3)).body("operations[0].params.tolerance", equalTo(0.01f));
        String answer = as(owner).when().get(path).then().statusCode(200).body("references", hasSize(3))
                .extract().asString();
        as(owner).body(answer).when().put(path).then().statusCode(200); // what GET gives, PUT takes
        as(owner).body("{\"name\":\"Empty\"}").when().put(path).then().statusCode(200).body("references", hasSize(0))
                .body("operations", hasSize(0)).body("$", not(hasKey("description")));
        as(owner).when().delete(path).then().statusCode(204);
        as(owner).when().get(path).then().statusCode(404);
        as(owner).when().get(SCENARIOS + "/" + scenario).then().statusCode(200);
    }

    /** Every example with steps is stored, and says whether it could run. */
    @Test
    void theStepsAreCheckedAndStored() {
        String ready = USE_CASES + "/" + created(owner, USE_CASES, UseCaseExamples.CREATE_STEPS);
        String answer = as(owner).when().get(ready).then().statusCode(200).body("status", equalTo("READY"))
                .body("missing", hasSize(0)).body("steps.name", contains("wave", "smooth", "normalized", "changed"))
                .body("steps[1].input", contains("wave")).body("config.window", equalTo(3))
                .body("output", equalTo("normalized")).extract().asString();
        as(owner).body(answer).when().put(ready).then().statusCode(200).body("status", equalTo("READY"));
        as(owner).body(answer.replace("\"window\":3", "\"size\":3")).when().put(ready).then().statusCode(200)
                .body("status", equalTo("DRAFT")).body("missing", contains("config.window"));

        as(owner).body(withIds(UseCaseExamples.CREATE_TRADING)).when().post(USE_CASES).then().statusCode(201)
                .body("missing", contains("steps[0].scenario.projectId", "steps[1].scenario.projectId"));
        String audio = withIds(UseCaseExamples.CREATE_AUDIO.replace("\"id\":5", "\"id\":" + scenario));
        as(owner).body(audio).when().post(USE_CASES).then().statusCode(201)
                .body("missing", contains("steps[0].scenario.projectId", "steps[1].project.steps"));
        as(owner).body("{\"steps\":[{\"kind\":\"RPN\",\"operation\":\"norm\"}]}")
                .when().put(PROJECTS + "/" + project + "/pipeline").then().statusCode(200);
        String path = USE_CASES + "/" + as(owner).body(audio).when().post(USE_CASES).then().statusCode(201)
                .body("steps[1].pipelineVersion", equalTo(1)).body("missing", contains("steps[0].scenario.projectId"))
                .extract().path("id");
        as(owner).when().delete(SCENARIOS + "/" + scenario).then().statusCode(204);
        as(owner).when().get(path).then().statusCode(200).body("missing", contains("steps[0].id"));
    }

    @Test
    void itIsPersonal() {
        String path = USE_CASES + "/" + created(owner, USE_CASES, withIds(UseCaseExamples.CREATE));
        as(member).when().get(USE_CASES).then().statusCode(200).body("$", hasSize(0));
        as(member).when().get(path).then().statusCode(404);
        as(member).body(UseCaseExamples.CREATE_IDEA).when().put(path).then().statusCode(404);
        as(member).when().delete(path).then().statusCode(404);
        as(member).body(withIds(UseCaseExamples.CREATE)).when().post(USE_CASES).then().statusCode(400)
                .body("details[0].field", equalTo("references[0].id"));
        as(admin).when().get(USE_CASES).then().statusCode(200).body("name", hasItem("EURUSD analysis"));
        as(admin).when().get(path).then().statusCode(200).body("createdBy", equalTo(users.get("usecase-owner")));
        TestAuth.givenAs("VIEWER").when().get(USE_CASES).then().statusCode(403);
        RestAssured.given().when().get(USE_CASES).then().statusCode(401);
    }

    /** P1: what is gone stays in the list and says so. */
    @Test
    void deletedObjectsAreNotAvailable() {
        String path = USE_CASES + "/" + created(owner, USE_CASES, withIds(UseCaseExamples.CREATE));
        as(owner).when().delete(SCENARIOS + "/" + scenario).then().statusCode(204);
        as(owner).when().get(path).then().statusCode(200).body("references.available", contains(true, false));
        as(owner).body(withIds(UseCaseExamples.CREATE)).when().put(path).then().statusCode(200)
                .body("references.available", contains(true, false));
        as(owner).body(withIds(UseCaseExamples.CREATE)).when().post(USE_CASES).then().statusCode(400)
                .body("details[0].field", equalTo("references[1].id"));
    }

    @Test
    void aWorkspaceOpensIt() {
        int idea = created(owner, USE_CASES, UseCaseExamples.CREATE_IDEA);
        String body = "{\"name\":\"Ideas\",\"objectType\":\"USE_CASE\",\"objectId\":" + idea + "}";
        as(member).body(body).when().post("/api/v1/workspaces").then().statusCode(400);
        int workspace = created(owner, "/api/v1/workspaces", body);
        as(owner).when().delete(USE_CASES + "/" + idea).then().statusCode(204);
        as(owner).when().get("/api/v1/workspaces/" + workspace).then().statusCode(200)
                .body("objectAvailable", equalTo(false));
    }

    @Test
    void wrongRequestsAreRefused() {
        as(owner).body("{\"name\":\" \"}").when().post(USE_CASES).then().statusCode(400);
        as(owner).body("{\"name\":\"x\",\"references\":[{\"type\":\"USE_CASE\",\"id\":1}]}").when().post(USE_CASES).then()
                .statusCode(400).body("details[0].field", equalTo("type"));
        as(owner).body("{\"name\":\"x\",\"operations\":[{\"params\":{}}]}").when().post(USE_CASES).then().statusCode(400)
                .body("details[0].field", equalTo("name"));
        as(owner).body(UseCaseExamples.CREATE_STEPS.replace("[\"wave\"]", "[\"normalized\"]")).when().post(USE_CASES).then()
                .statusCode(400).body("details[0].field", equalTo("steps[1].input"));
        as(owner).body(UseCaseExamples.CREATE_STEPS.replace("window movavg", "window movavgg -")).when().post(USE_CASES)
                .then().statusCode(201).body("missing", contains("config.movavgg"));
        as(owner).body(UseCaseExamples.CREATE_STEPS.replace("window movavg", "window #")).when().post(USE_CASES).then()
                .statusCode(400).body("details[0].field", equalTo("steps[1].operation"));
        as(owner).body(withIds(UseCaseExamples.CREATE_AUDIO.replace("\"id\":5", "\"id\":999999"))).when().post(USE_CASES)
                .then().statusCode(400).body("details[0].field", equalTo("steps[0].id"));
        as(owner).when().get(USE_CASES).then().body("$", hasSize(1));
    }
}
