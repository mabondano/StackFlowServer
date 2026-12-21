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
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.merlab.stackflow.contract.pipeline.PipelineExamples;
import com.merlab.stackflow.contract.project.ProjectExamples;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.SignalStore;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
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

    @Inject
    SignalStore signals;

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
                PipelineExamples.SAVE_CLUSTERS, PipelineExamples.SAVE_MERLYNIX, PipelineExamples.SAVE_EMPTY)) {
            version++;
            as(owner).body(example).when().put(pipeline).then().statusCode(200).body("version", equalTo(version))
                    .body("current", equalTo(true)).body("createdBy", equalTo(users.get("pipeline-owner")));
        }
        as(member).when().get(pipeline + "/versions?limit=3").then().statusCode(200).body("total", equalTo(5))
                .body("items.version", contains(5, 4, 3)).body("items.current", contains(true, false, false))
                .body("items[2].steps[0].params.params.k", equalTo("$k"));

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

    /** The example of Swagger gives the same in parts as at once; a stored result can be longer than a stack. */
    @Test
    void longDataRunsInParts() {
        as(owner).body(PipelineExamples.SAVE_PRICES).when().put(pipeline).then().statusCode(200);
        ValidatableResponse parts = result(owner, run(owner, PipelineExamples.RUN_PARTS))
                .body("result.saved.size()", equalTo(1));
        ValidatableResponse whole = result(owner, run(owner, PipelineExamples.RUN_PARTS.replaceFirst("\"batch\".*?},", "")));
        assertEquals(whole.extract().<Object>path("result.outputs"), parts.extract().path("result.outputs"));

        String stored = signals.save("pipeline-owner",
                StackElement.signal(new Random(1).doubles(1_200_000).boxed().toList()));
        String run = "{\"data\":[{\"ref\":\"" + stored + "\"}],\"config\":{\"window\":20}";
        String job = run(owner, run + ",\"batch\":{\"chunkSize\":100000,\"overlap\":19,\"parallelism\":4}}");
        ValidatableResponse large = result(owner, job).body("result.outputs.size()", equalTo(1));
        String saved = large.extract().path("result.saved[0]");
        large.body("result.outputs[0].ref", equalTo(saved)).body("result.outputs[0].type", equalTo("SIGNAL"));
        as(owner).when().get("/api/v1/signals/" + saved.substring("signal:".length())).then().statusCode(200)
                .body("length", equalTo(1_200_000)).body("name", equalTo("EURUSD smoothed"));
        as(owner).when().get("/api/v1/signals?limit=50").then().extract().<List<Integer>>path("items.id")
                .forEach(id -> as(owner).when().delete("/api/v1/signals/" + id).then().statusCode(204));

        as(owner).body(PipelineExamples.SAVE_VOICE).when().put(pipeline).then().statusCode(200);
        as(owner).body(PipelineExamples.RUN_VOICE.replaceFirst("\\{", "{\"batch\":{},")).when().post(pipeline + "/runs")
                .then().statusCode(400).body("details.field", contains("steps[0].operation", "steps[2].operation"));
        as(owner).body("{\"batch\":{\"chunkSize\":0}}").when().post(pipeline + "/runs").then().statusCode(400)
                .body("details[0].field", equalTo("chunkSize"));
    }

    private String run(String token, String body) {
        return as(token).body(body).when().post(pipeline + "/runs").then().statusCode(202)
                .body("type", equalTo("ML_PIPELINE")).extract().path("jobId");
    }

    /** Waits for the end of the job. */
    private static ValidatableResponse result(String token, String job) {
        for (int i = 0; i < 300; i++) {
            Response answer = as(token).when().get("/api/v1/jobs/" + job + "/result");
            if (answer.statusCode() != 409) {
                return answer.then().statusCode(200);
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new AssertionError("job " + job + " does not end");
    }

    /** The programs of Swagger give the same numbers as the expression and the algorithm alone. */
    @Test
    void everyExampleRuns() {
        as(owner).body(PipelineExamples.SAVE_VOICE).when().put(pipeline).then().statusCode(200);
        List<List<Float>> alone = as(owner).body("""
                {"expression":"norm 0.2 lpf fft","inputs":[{"type":"SIGNAL",
                 "value":[0.0,0.7,1.0,0.7,0.0,-0.7,-1.0,-0.7]}]}""").when().post("/api/v1/stack/evaluate").then()
                .statusCode(200).extract().path("stack[0].value");
        String job = run(member, PipelineExamples.RUN_VOICE);
        result(member, job).body("status", equalTo("COMPLETED")).body("result.projectId", equalTo(project))
                .body("result.pipelineVersion", equalTo(1)).body("result.config.cutoff", equalTo(0.2f))
                .body("result.outputs.type", contains("COMPLEX_VECTOR")).body("result.outputs[0].value", equalTo(alone))
                .body("result.data.size()", equalTo(0)).body("result.saved.size()", equalTo(0));
        as(member).when().get("/api/v1/jobs/" + job + "/events").then().statusCode(200)
                .body("events.findAll { it.node != null }.collect { it.node + ' ' + it.status }", contains(
                        "steps[0] STARTED", "steps[0] COMPLETED", "steps[1] STARTED", "steps[1] COMPLETED",
                        "steps[2] STARTED", "steps[2] COMPLETED"));

        as(owner).body(PipelineExamples.SAVE_PRICES).when().put(pipeline).then().statusCode(200);
        String saved = result(owner, run(owner, PipelineExamples.RUN_PRICES)).body("result.pipelineVersion", equalTo(2))
                .body("result.outputs.type", contains("SIGNAL")).extract().path("result.saved[0]");
        as(owner).when().get("/api/v1/signals/" + saved.substring("signal:".length())).then().statusCode(200)
                .body("name", equalTo("EURUSD smoothed")).body("length", equalTo(6));

        as(owner).body(PipelineExamples.SAVE_MERLYNIX).when().put(pipeline).then().statusCode(200);
        result(owner, run(owner, PipelineExamples.RUN_MERLYNIX)).body("result.outputs.type", contains("SCALAR"))
                .body("result.alerts.signal", contains("REVIEW"))
                .body("result.alerts.message", contains("The fast mean goes above"));

        as(owner).body(PipelineExamples.SAVE_CLUSTERS).when().put(pipeline).then().statusCode(200);
        List<Float> groups = result(owner, run(owner, PipelineExamples.RUN_CLUSTERS))
                .body("result.outputs.type", contains("VECTOR")).extract().path("result.outputs[0].value");
        assertEquals(groups.get(0), groups.get(1));
        assertEquals(groups.get(2), groups.get(3));
        assertNotEquals(groups.get(0), groups.get(2));
    }

    @Test
    void whatCannotRunGivesNoJob() {
        as(owner).when().post(pipeline + "/runs").then().statusCode(409).body("details.field", contains("steps"));
        as(owner).body(PipelineExamples.SAVE_VOICE).when().put(pipeline).then().statusCode(200);
        as(owner).body("{}").when().post(pipeline + "/runs").then().statusCode(409)
                .body("details.field", contains("config.cutoff", "data"));
        as(owner).body("{\"data\":[{\"ref\":\"signal:999999999\"}],\"config\":{\"cutoff\":0.2}}").when()
                .post(pipeline + "/runs").then().statusCode(409).body("details.field", contains("signal:999999999"));
        as(owner).body("{\"version\":9}").when().post(pipeline + "/runs").then().statusCode(400)
                .body("details[0].field", equalTo("version"));
        as(owner).body("{\"config\":{\"mean\":1}}").when().post(pipeline + "/runs").then().statusCode(400)
                .body("details[0].field", equalTo("config.mean"));
        as(stranger).body(PipelineExamples.RUN_VOICE).when().post(pipeline + "/runs").then().statusCode(404);
        as(owner).when().get("/api/v1/jobs").then().statusCode(200).body("total", equalTo(0));
    }

    /** DISENO_GSM §8: lent to run, not to read; and {@code /jobs} is no way around it. */
    @Test
    void stepsAreTriedWithoutSavingThem() {
        String path = pipeline + "/trace";
        as(owner).body(PipelineExamples.TRACE).post(path).then().statusCode(200).body("start.size()", equalTo(1))
                .body("steps.stack.size()", equalTo(3)).body("steps[0].stack.size()", equalTo(2))
                .body("steps[2].stack[0].type", equalTo("SCALAR")).body("steps.message", everyItem(nullValue()));
        as(owner).body("""
                {"steps":[{"kind":"RPN","operation":"abs"},{"kind":"SAVE","operation":"signal:traced"},
                          {"kind":"RPN","operation":"drop drop"},{"kind":"RPN","operation":"abs"}],
                 "stackSnapshot":[{"type":"SIGNAL","value":[1,-2,3]}]}""").post(path).then().statusCode(200)
                .body("steps.size()", equalTo(3)).body("steps[1].stack[0].value[1]", equalTo(2.0f))
                .body("steps[2].message", notNullValue()).body("steps[2].stack", nullValue());
        as(owner).get("/api/v1/signals").then().body("items.name", not(hasItem("traced")));
        as(owner).body("""
                {"steps":[{"kind":"RPN","operation":"low-pass"}]}""").post(path).then().statusCode(400);
    }

    @Test
    void theOwnerLendsTheDataOfThePipeline() {
        String lent = as(owner).body("""
                {"expression":"save","inputs":[{"type":"SIGNAL","value":[1.0,2.0,4.0]}]}""").when()
                .post("/api/v1/stack/evaluate").then().statusCode(200).extract().path("saved[0]");
        String signal = "/api/v1/signals/" + lent.substring("signal:".length());
        as(owner).body("{\"steps\":[{\"kind\":\"LOAD\",\"operation\":\"" + lent + "\"},"
                + "{\"kind\":\"RPN\",\"operation\":\"mean\"}]}").when().put(pipeline).then().statusCode(200);
        result(member, run(member, "{}")).body("result.data[0].ref", equalTo(lent))
                .body("result.data[0].sha256", matchesPattern("[0-9a-f]{64}"))
                .body("result.outputs.type", contains("SCALAR"));
        as(member).when().get(signal).then().statusCode(404);

        String job = as(stranger).body("{\"type\":\"ML_PIPELINE\",\"payload\":{\"projectId\":" + project + "}}").when()
                .post("/api/v1/jobs").then().statusCode(202).extract().path("jobId");
        result(stranger, job).body("status", equalTo("FAILED")).body("error.code", equalTo("NOT_FOUND"));

        as(owner).body(PipelineExamples.SAVE_VOICE).when().put(pipeline).then().statusCode(200);
        as(member).body("{\"version\":1}").when().post(pipeline + "/runs").then().statusCode(409)
                .body("details.field", contains(lent));
    }

    @Test
    void deletingTheProjectDeletesThePipeline() {
        as(owner).body(PipelineExamples.SAVE_VOICE).when().put(pipeline).then().statusCode(200);
        as(owner).when().delete(PROJECTS + "/" + project).then().statusCode(204);
        as(owner).when().get(pipeline).then().statusCode(404);
    }
}
