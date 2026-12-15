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
import static org.hamcrest.Matchers.not;

import com.merlab.stackflow.contract.project.ProjectExamples;
import com.merlab.stackflow.contract.workspace.WorkspaceExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /workspaces} (GSM4.3) in the running application, with an owner and a member of a project, and an ADMIN. */
@QuarkusTest
class WorkspaceResourceTest {

    private static final String PROJECTS = "/api/v1/projects";
    private static final String USERS = "/api/v1/users";
    private static final String WORKSPACES = "/api/v1/workspaces";
    private static final String PASSWORD = "Workspace-Test-2026";

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String member;
    private String admin;
    private int project;

    @BeforeEach
    void createUsersAndAProject() {
        owner = login("workspace-owner", "ANALYST");
        member = login("workspace-member", "ANALYST");
        admin = login("workspace-admin", "ADMIN");
        project = as(owner).body(ProjectExamples.CREATE).when().post(PROJECTS).then().statusCode(201)
                .extract().path("id");
    }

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

    private String forProject(String example) {
        return example.replace("\"objectId\":4", "\"objectId\":" + project);
    }

    private int create(String token, String example) {
        return as(token).body(forProject(example)).when().post(WORKSPACES).then().statusCode(201).extract().path("id");
    }

    @Test
    void theExamplesAreStoredChangedAndDeleted() {
        int first = create(owner, WorkspaceExamples.CREATE);
        int second = create(owner, WorkspaceExamples.CREATE_MINIMAL);
        as(owner).when().get(WORKSPACES).then().statusCode(200).body("id", contains(first, second))
                .body("objectAvailable", contains(true, true)).body("[0].uiState.zoom", equalTo(1.25f))
                .body("[0].uiState.panels.console", equalTo(false)).body("[1]", not(hasKey("uiState")));
        as(owner).body(forProject(WorkspaceExamples.UPDATE)).when().put(WORKSPACES + "/" + first).then().statusCode(200)
                .body("uiState.layout", equalTo("Results"));
        as(owner).when().get(WORKSPACES + "/" + first).then().statusCode(200).body("uiState.layout", equalTo("Results"))
                .body("objectId", equalTo(project));
        as(owner).when().delete(WORKSPACES + "/" + first).then().statusCode(204);
        as(owner).when().get(WORKSPACES + "/" + first).then().statusCode(404);
        as(owner).when().get(PROJECTS + "/" + project).then().statusCode(200);
    }

    @Test
    void itIsPersonalAlsoInsideAProject() {
        int workspace = create(owner, WorkspaceExamples.CREATE);
        String path = WORKSPACES + "/" + workspace;
        as(member).body(forProject(WorkspaceExamples.CREATE)).when().post(WORKSPACES).then().statusCode(400)
                .body("details[0].field", equalTo("objectId"));
        String members = PROJECTS + "/" + project + "/members";
        as(owner).body("{\"userId\":" + users.get("workspace-member") + "}").when().post(members).then().statusCode(201);
        int own = create(member, WorkspaceExamples.CREATE);
        as(member).when().get(WORKSPACES).then().body("id", contains(own));
        as(member).when().get(path).then().statusCode(404);
        as(member).body(forProject(WorkspaceExamples.UPDATE)).when().put(path).then().statusCode(404);
        as(member).when().delete(path).then().statusCode(404);
        as(admin).when().get(WORKSPACES).then().body("id", hasItem(workspace)).body("id", hasItem(own));
        as(admin).when().get(path).then().statusCode(200).body("objectAvailable", equalTo(true));

        as(owner).when().delete(members + "/" + users.get("workspace-member")).then().statusCode(204);
        as(member).when().get(WORKSPACES + "/" + own).then().statusCode(200).body("objectAvailable", equalTo(false));
        as(login("workspace-viewer", "VIEWER")).when().get(WORKSPACES).then().statusCode(403);
        RestAssured.given().when().get(WORKSPACES).then().statusCode(401);
    }

    /** P1: the workspace stays and tells it; it can still be changed. */
    @Test
    void aDeletedProjectIsNotAvailable() {
        int workspace = create(owner, WorkspaceExamples.CREATE);
        as(owner).when().delete(PROJECTS + "/" + project).then().statusCode(204);
        as(owner).when().get(WORKSPACES).then().statusCode(200).body("objectAvailable", contains(false));
        as(owner).body(forProject(WorkspaceExamples.UPDATE)).when().put(WORKSPACES + "/" + workspace).then()
                .statusCode(200).body("objectAvailable", equalTo(false)).body("uiState.layout", equalTo("Results"));
    }

    @Test
    void wrongRequestsAreRefused() {
        for (String type : List.of("SCENARIO", "USE_CASE")) {
            as(owner).body("{\"name\":\"x\",\"objectType\":\"" + type + "\",\"objectId\":1}").when().post(WORKSPACES).then()
                    .statusCode(400).body("details[0].field", equalTo("objectId"));
        }
        for (String type : List.of("AGENT", "MCP_SERVER")) {
            as(owner).body("{\"name\":\"x\",\"objectType\":\"" + type + "\",\"objectId\":1}").when().post(WORKSPACES).then()
                    .statusCode(400).body("details[0].field", equalTo("objectType"));
        }
        as(owner).body("{\"name\":\"x\",\"objectType\":\"PROJECT\",\"objectId\":" + project + ",\"uiState\":{\"a\":\""
                + "x".repeat(262_144) + "\"}}").when().post(WORKSPACES).then().statusCode(400)
                .body("details[0].field", equalTo("uiState"));
        as(owner).when().get(WORKSPACES).then().body("size()", equalTo(0));
    }
}
