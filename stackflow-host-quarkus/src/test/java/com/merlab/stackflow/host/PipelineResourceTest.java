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
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.pipeline.PipelineExamples;
import com.merlab.stackflow.contract.project.ProjectExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /projects/{id}/pipeline} (GSM2.4) in the running application, with an owner, a member and a stranger. */
@QuarkusTest
class PipelineResourceTest {

    private static final String PROJECTS = "/api/v1/projects";
    private static final String USERS = "/api/v1/users";
    private static final String PASSWORD = "Pipeline-Test-2026";

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String member;
    private String stranger;
    private String admin;
    private int project;
    private String pipeline;

    @BeforeEach
    void createUsersAndAProject() {
        owner = login("pipeline-owner", "ANALYST");
        member = login("pipeline-member", "ANALYST");
        stranger = login("pipeline-stranger", "ANALYST");
        admin = login("pipeline-admin", "ADMIN");
        project = as(owner).body(ProjectExamples.CREATE).when().post(PROJECTS).then().statusCode(201)
                .extract().path("id");
        as(owner).body("{\"userId\":" + users.get("pipeline-member") + "}").when()
                .post(PROJECTS + "/" + project + "/members").then().statusCode(201);
        pipeline = PROJECTS + "/" + project + "/pipeline";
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

    /** The programs of Swagger with the real MerLabCore, and back to the first one. */
    @Test
    void everyExampleIsSavedAsAVersion() {
        as(member).when().get(pipeline).then().statusCode(200).body("projectId", equalTo(project))
                .body("steps.size()", equalTo(0)).body("$", not(hasKey("version")));
        as(member).when().get(pipeline + "/versions").then().statusCode(200).body("total", equalTo(0));

        int version = 0;
        for (String example : List.of(PipelineExamples.SAVE_VOICE, PipelineExamples.SAVE_PRICES,
                PipelineExamples.SAVE_CLUSTERS, PipelineExamples.SAVE_EMPTY)) {
            version++;
            as(owner).body(example).when().put(pipeline).then().statusCode(200).body("version", equalTo(version))
                    .body("current", equalTo(true)).body("createdBy", equalTo(users.get("pipeline-owner")));
        }
        as(member).when().get(pipeline + "/versions?limit=3").then().statusCode(200).body("total", equalTo(4))
                .body("items.version", contains(4, 3, 2)).body("items.current", contains(true, false, false))
                .body("items[1].steps[0].params.params.k", equalTo("$k"));

        as(owner).body(PipelineExamples.USE_VERSION).when().put(pipeline + "/current-version").then().statusCode(200)
                .body("projectId", equalTo(project)).body("version", equalTo(1));
        as(member).when().get(pipeline).then().statusCode(200).body("version", equalTo(1))
                .body("steps.operation", contains("norm", "cutoff lpf", "fft"));
        as(owner).body("{\"version\":9}").when().put(pipeline + "/current-version").then().statusCode(400)
                .body("details[0].field", equalTo("version"));
        TestAuth.given().when().get("/api/v1/history?entity=PROJECT&limit=5").then().statusCode(200)
                .body("items.description", hasItem("pipeline version 1 in use"));
    }

    @Test
    void whoMayDoWhat() {
        as(member).body(PipelineExamples.SAVE_VOICE).when().put(pipeline).then().statusCode(403)
                .body("message", equalTo("Only the owner or an ADMIN may change the pipeline of project " + project));
        as(member).body(PipelineExamples.USE_VERSION).when().put(pipeline + "/current-version").then().statusCode(403);
        as(stranger).when().get(pipeline).then().statusCode(404);
        as(stranger).when().get(pipeline + "/versions").then().statusCode(404);
        as(stranger).body(PipelineExamples.SAVE_VOICE).when().put(pipeline).then().statusCode(404);
        as(admin).body(PipelineExamples.SAVE_VOICE).when().put(pipeline).then()
                .statusCode(200);
        as(login("pipeline-viewer", "VIEWER")).when().get(pipeline).then().statusCode(403);
        RestAssured.given().when().get(pipeline).then().statusCode(401);
        as(owner).when().get(PROJECTS + "/" + project).then().statusCode(200); // /projects still answers
    }

    @Test
    void wrongStepsAreNamedAndNothingIsSaved() {
        as(owner).body("""
                {"steps":[{"kind":"RPN","operation":"low-pass"},{"kind":"RPN","operation":"fft"},
                 {"kind":"LOAD","operation":"signal:999999999"},
                 {"kind":"ALGORITHM","operation":"com.merlab.signals.ml.KMeansProcessor2",
                  "params":{"params":{"k":"$k"},"actions":[{"name":"guess"}]}}]}""")
                .when().put(pipeline).then().statusCode(400).body("details.field", contains("steps[0].operation",
                        "steps[3].params.actions[0].name"));
        as(owner).body("{\"steps\":[{\"kind\":\"LOAD\",\"operation\":\"signal:999999999\"}]}").when().put(pipeline).then()
                .statusCode(400).body("details[0].message", equalTo("the owner of the project has no signal:999999999"));
        as(owner).body("{\"steps\":[{\"kind\":\"SCRIPT\",\"operation\":\"x\"}]}").when().put(pipeline).then()
                .statusCode(400);
        as(owner).body("{}").when().put(pipeline).then().statusCode(400);
        as(owner).when().get(pipeline + "/versions").then().body("total", equalTo(0));
    }

    /** Eight at the same time: each gets its own number. */
    @Test
    void savingAtTheSameTimeLosesNoVersion() {
        List<CompletableFuture<Integer>> answers = IntStream.range(0, 8).mapToObj(i -> CompletableFuture.supplyAsync(
                () -> as(owner).body(PipelineExamples.SAVE_VOICE).when().put(pipeline).then().statusCode(200)
                        .extract().<Integer>path("version"))).toList();
        assertEquals(new TreeSet<>(List.of(1, 2, 3, 4, 5, 6, 7, 8)),
                new TreeSet<>(answers.stream().map(CompletableFuture::join).toList()));
        as(owner).when().get(pipeline).then().statusCode(200).body("version", equalTo(8));
        IntStream.rangeClosed(1, 8).mapToObj(i -> CompletableFuture.runAsync(() -> as(owner).body("{\"version\":" + i + "}")
                .when().put(pipeline + "/current-version").then().statusCode(200))).toList()
                .forEach(CompletableFuture::join);
    }

    @Test
    void deletingTheProjectDeletesThePipeline() {
        as(owner).body(PipelineExamples.SAVE_VOICE).when().put(pipeline).then().statusCode(200);
        as(owner).when().delete(PROJECTS + "/" + project).then().statusCode(204);
        as(owner).when().get(pipeline).then().statusCode(404);
    }
}
