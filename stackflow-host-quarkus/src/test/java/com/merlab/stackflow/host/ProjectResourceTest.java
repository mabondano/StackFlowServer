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
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.project.ProjectExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@code /projects} (C4.2) and their members (C4.3) in the running application, on stackflowdb_test, with real users: an owner, a member and a
 * stranger. Everything is deleted at the end.
 */
@QuarkusTest
class ProjectResourceTest {

    private static final String PROJECTS = "/api/v1/projects";
    private static final String USERS = "/api/v1/users";
    private static final String PASSWORD = "Project-Test-2026";

    @Inject
    DataSource dataSource;

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String member;
    private String stranger;
    private String admin;
    private int project;

    @BeforeEach
    void createUsersAndAProject() throws SQLException {
        owner = login("project-owner", "ANALYST");
        member = login("project-member", "ANALYST");
        stranger = login("project-stranger", "ANALYST");
        admin = login("project-admin", "ADMIN");
        project = as(owner).body(ProjectExamples.CREATE).when().post(PROJECTS).then().statusCode(201)
                .body("name", equalTo("Audio filters"))
                .body("ownerId", equalTo(users.get("project-owner")))
                .extract().path("id");
        sql("INSERT INTO project_users (project_id, user_id) VALUES (?, ?)", project, users.get("project-member"));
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

    private void sql(String statement, int first, int second) throws SQLException {
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(statement)) {
            ps.setInt(1, first);
            ps.setInt(2, second);
            assertEquals(1, ps.executeUpdate());
        }
    }

    @Test
    void ownerMemberAndAdminSeeItAStrangerDoesNot() {
        for (String token : new String[] {owner, member, admin}) {
            as(token).when().get(PROJECTS).then().statusCode(200).body("id", hasItem(project));
            as(token).when().get(PROJECTS + "/" + project).then().statusCode(200)
                    .body("description", equalTo("FFT and low-pass experiments with voice recordings"));
        }
        as(stranger).when().get(PROJECTS).then().statusCode(200).body("size()", equalTo(0));
        as(stranger).when().get(PROJECTS + "/" + project).then().statusCode(404)
                .body("message", equalTo("Project not found: " + project));
    }

    @Test
    void onlyOwnerAndAdminChangeAndDeleteIt() {
        as(owner).body(ProjectExamples.UPDATE).when().put(PROJECTS + "/" + project).then().statusCode(200)
                .body("description", equalTo("Low-pass at 3.4 kHz works best for voice"));
        as(admin).body(ProjectExamples.CREATE_MINIMAL).when().put(PROJECTS + "/" + project).then().statusCode(200)
                .body("name", equalTo("EURUSD daily signals"))
                .body("description", nullValue())
                .body("ownerId", equalTo(users.get("project-owner")));
        as(member).body(ProjectExamples.UPDATE).when().put(PROJECTS + "/" + project).then().statusCode(403)
                .body("code", equalTo("FORBIDDEN"))
                .body("message", equalTo("Only the owner or an ADMIN may change project " + project));
        as(member).when().delete(PROJECTS + "/" + project).then().statusCode(403);
        as(stranger).when().delete(PROJECTS + "/" + project).then().statusCode(404);

        as(owner).when().delete(PROJECTS + "/" + project).then().statusCode(204);
        as(owner).when().get(PROJECTS + "/" + project).then().statusCode(404);
    }

    @Test
    void aProjectWithoutNameIs400AndAViewerGets403() {
        as(owner).body("{\"description\":\"no name\"}").when().post(PROJECTS).then().statusCode(400)
                .body("details[0].field", equalTo("name"));
        String viewer = login("project-viewer", "VIEWER");
        as(viewer).when().get(PROJECTS).then().statusCode(403);
        RestAssured.given().when().get(PROJECTS).then().statusCode(401);
    }

    @Test
    void aProjectWithSignalsAndAnOwnerAreNotDeleted() throws SQLException {
        TestAuth.given().when().delete(USERS + "/" + users.get("project-owner")).then().statusCode(409)
                .body("message", equalTo("User " + users.get("project-owner") + " still owns 1 project(s)"));

        sql("INSERT INTO signals (name, project_id, user_id) VALUES ('project-signal', ?, ?)", project,
                users.get("project-owner"));
        try {
            as(owner).when().delete(PROJECTS + "/" + project).then().statusCode(409)
                    .body("message", equalTo("Project " + project + " still has signals"));
        } finally {
            sql("DELETE FROM signals WHERE project_id = ? AND user_id = ?", project, users.get("project-owner"));
        }
    }

    /** C4.3: being a member decides whether a user sees the project. */
    @Test
    void theOwnerAddsAndRemovesMembers() {
        String members = PROJECTS + "/" + project + "/members";
        int strangerId = users.get("project-stranger");
        String body = "{\"userId\":" + strangerId + "}";
        as(owner).body(body).when().post(members).then().statusCode(201)
                .body("userId", equalTo(strangerId)).body("username", equalTo("project-stranger"));
        as(stranger).when().get(PROJECTS + "/" + project).then().statusCode(200);
        as(admin).when().get(members).then().statusCode(200)
                .body("username", contains("project-member", "project-stranger"));
        as(owner).body(body).when().post(members).then().statusCode(409).body("code", equalTo("CONFLICT"));

        as(owner).when().delete(members + "/" + strangerId).then().statusCode(204);
        as(stranger).when().get(PROJECTS + "/" + project).then().statusCode(404);
        as(owner).when().delete(members + "/" + strangerId).then().statusCode(404)
                .body("message", equalTo("User " + strangerId + " is not a member of project " + project));
    }

    @Test
    void membersAreManagedOnlyByTheOwner() {
        String members = PROJECTS + "/" + project + "/members";
        as(member).when().get(members).then().statusCode(403)
                .body("message", equalTo("Only the owner or an ADMIN may manage the members of project " + project));
        as(stranger).when().get(members).then().statusCode(404);
        as(owner).body("{\"userId\":" + users.get("project-owner") + "}").when().post(members).then().statusCode(409);
        as(owner).body("{\"userId\":2147483647}").when().post(members).then().statusCode(400)
                .body("details[0].field", equalTo("userId"));
        as(owner).body("{}").when().post(members).then().statusCode(400).body("details[0].field", equalTo("userId"));
    }
}
