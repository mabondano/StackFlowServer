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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.job.ScheduleExamples;
import com.merlab.stackflow.contract.pipeline.PipelineExamples;
import com.merlab.stackflow.contract.project.ProjectExamples;
import com.merlab.stackflow.contract.scenario.ScenarioExamples;
import com.merlab.stackflow.jobs.ScheduleService;
import com.merlab.stackflow.scenario.ScenarioManager;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The runs of {@code /scenarios} (GSM6.3, GSM7) in the running application, with the real MerLabCore. */
@QuarkusTest
class ScenarioRunResourceTest {

    private static final String PROJECTS = "/api/v1/projects";
    private static final String USERS = "/api/v1/users";
    private static final String SCENARIOS = "/api/v1/scenarios";
    private static final String PASSWORD = "Runs-Test-2026";

    @Inject
    ScheduleService schedules;

    @Inject
    ScenarioManager scenarios;

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String member;
    private String admin;
    private int project;

    @BeforeEach
    void createUsersAndAProject() {
        owner = login("runs-owner", "ANALYST");
        member = login("runs-member", "ANALYST");
        admin = login("runs-admin", "ADMIN");
        project = as(owner).body(ProjectExamples.CREATE).when().post(PROJECTS).then().statusCode(201)
                .extract().path("id");
        as(owner).body("{\"userId\":" + users.get("runs-member") + "}").when().post(PROJECTS + "/" + project + "/members")
                .then().statusCode(201);
        pipeline(PipelineExamples.SAVE_VOICE);
    }

    @AfterEach
    void deleteEverything() {
        as(admin).when().delete(PROJECTS + "/" + project); // its scenarios become drafts and go with their users
        users.values().forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
    }

    private void pipeline(String program) {
        as(owner).body(program).when().put(PROJECTS + "/" + project + "/pipeline").then().statusCode(200);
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

    /** The example scenario, which can run with the pipeline voice. */
    private int scenario(String token) {
        return create(token, ScenarioExamples.UPDATE.replace("\"projectId\":4", "\"projectId\":" + project));
    }

    private static int create(String token, String body) {
        return as(token).body(body).when().post(SCENARIOS).then().statusCode(201).extract().path("id");
    }

    private static String run(String token, int scenario, String body) {
        return as(token).body(body).when().post(SCENARIOS + "/" + scenario + "/runs").then().statusCode(202)
                .body("type", equalTo("ML_SCENARIO")).header("Location", containsString("/jobs/")).extract().path("jobId");
    }

    private static ValidatableResponse history(String token, int scenario) {
        return as(token).when().get(SCENARIOS + "/" + scenario + "/runs").then().statusCode(200);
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

    @Test
    void fixedAndLatest() {
        int id = scenario(owner);
        pipeline("{\"steps\":[{\"kind\":\"RPN\",\"operation\":\"mean\"}]}");
        String first = run(owner, id, ScenarioExamples.RUN_FIXED);
        int firstRun = result(owner, first).body("status", equalTo("COMPLETED"))
                .body("result.runs", hasSize(1)).body("result.runs[0].scenarioId", equalTo(id))
                .body("result.runs[0].status", equalTo("COMPLETED")).extract().path("result.runs[0].runId");
        result(member, run(member, id, ScenarioExamples.RUN_LATEST)).body("status", equalTo("COMPLETED"));
        history(member, id).body("total", equalTo(2)).body("items.revision", contains("LATEST", "FIXED"))
                .body("items.pipelineVersion", contains(2, 1)).body("items.status", contains("COMPLETED", "COMPLETED"))
                .body("items.userId", contains(users.get("runs-member"), users.get("runs-owner")))
                .body("items[0].outputs.type", contains("SCALAR")).body("items[1].id", equalTo(firstRun))
                .body("items[1].jobId", equalTo(first)).body("items[1].projectId", equalTo(project))
                .body("items[1].steps.operation", contains("norm", "cutoff lpf", "fft"))
                .body("items[1].config.cutoff", equalTo(0.3f)).body("items[1].outputs.type", contains("COMPLEX_VECTOR"))
                .body("items[1]", not(hasKey("error"))).body("items[1].finishedAt", startsWith("20"));
        as(owner).when().get(SCENARIOS + "/" + id + "/runs?limit=1&offset=1").then().body("items.id", contains(firstRun));
        as(owner).when().get("/api/v1/jobs/" + first + "/events").then()
                .body("events.findAll { it.node != null }.node", contains("scenario:" + id,
                        "scenario:" + id + ".steps[0]", "scenario:" + id + ".steps[0]", "scenario:" + id + ".steps[1]",
                        "scenario:" + id + ".steps[1]", "scenario:" + id + ".steps[2]", "scenario:" + id + ".steps[2]",
                        "scenario:" + id));
        as(owner).when().delete(PROJECTS + "/" + project).then().statusCode(204);
        history(owner, id).body("items[1].steps.size()", equalTo(3)); // still readable
    }

    /** One fails while it runs, one is a draft, one is unknown; the good one runs. */
    @Test
    void manyAtOnce() {
        int good = scenario(owner);
        int bad = create(owner, "{\"name\":\"bad\",\"projectId\":" + project + ",\"config\":{\"cutoff\":0.2},"
                + "\"stackSnapshot\":[{\"type\":\"TEXT\",\"value\":\"no signal\"}]}");
        int draft = create(owner, "{\"name\":\"draft\"}");
        int foreign = create(member, "{\"name\":\"foreign\"}");
        String job = as(owner).body("{\"scenarioIds\":[" + bad + "," + draft + "," + foreign + "," + good + "," + bad + "]}")
                .when().post(SCENARIOS + "/runs").then().statusCode(202).body("accepted", contains(bad, good))
                .body("skipped.scenarioId", contains(draft, foreign))
                .body("skipped.reason", contains("NOT_READY", "NOT_FOUND"))
                .body("skipped[0].missing", contains("projectId")).body("job.type", equalTo("ML_SCENARIO"))
                .extract().path("job.jobId");
        result(owner, job).body("status", equalTo("COMPLETED")).body("result.runs.status", contains("FAILED", "COMPLETED"))
                .body("result.runs[0].error.message", startsWith("steps[0] norm"));
        history(owner, bad).body("items.status", contains("FAILED"))
                .body("items[0].error.code", not(equalTo("INTERNAL_ERROR")))
                .body("items[0].error.message", startsWith("steps[0] norm")).body("items[0]", not(hasKey("outputs")));
        history(owner, good).body("items.status", contains("COMPLETED")).body("items[0].jobId", equalTo(job));
        result(owner, run(owner, bad, "{}")).body("status", equalTo("FAILED"));

        as(owner).body("{\"scenarioIds\":[" + draft + ",999999999]}").when().post(SCENARIOS + "/runs").then().statusCode(409)
                .body("details.field", contains("scenario:" + draft, "scenario:999999999"))
                .body("details[0].message", equalTo("NOT_READY: projectId"));
    }

    @Test
    void whatCannotRunGivesNoJob() {
        int id = scenario(member);
        String runs = SCENARIOS + "/" + id + "/runs";
        int draft = create(owner, "{\"name\":\"draft\"}");
        as(owner).when().post(SCENARIOS + "/" + draft + "/runs").then().statusCode(409)
                .body("details.field", contains("projectId")).body("message", endsWith("missing: projectId"));
        as(member).when().post(SCENARIOS + "/" + draft + "/runs").then().statusCode(404);
        as(member).when().get(SCENARIOS + "/" + draft + "/runs").then().statusCode(404);
        as(owner).body("{\"revision\":\"OLD\"}").when().post(runs).then().statusCode(400);
        as(owner).body("{\"scenarioIds\":[]}").when().post(SCENARIOS + "/runs").then().statusCode(400);
        as(owner).when().delete(PROJECTS + "/" + project + "/members/" + users.get("runs-member")).then().statusCode(204);
        as(member).when().post(runs).then().statusCode(403);
        as(member).body("{\"scenarioIds\":[" + id + "]}").when().post(SCENARIOS + "/runs").then().statusCode(409)
                .body("details[0].message", equalTo("FORBIDDEN"));
        history(member, id).body("total", equalTo(0));
        for (String token : List.of(owner, member)) {
            as(token).when().get("/api/v1/jobs").then().statusCode(200).body("total", equalTo(0));
        }
    }

    /** {@code /jobs} is no way around the rules, and a foreign scenario keeps no trace of it. */
    @Test
    void theJobChecksAgain() {
        int id = scenario(owner);
        String stranger = login("runs-stranger", "ANALYST");
        String job = as(stranger).body("{\"type\":\"ML_SCENARIO\",\"payload\":{\"scenarioIds\":[" + id + "]}}").when()
                .post("/api/v1/jobs").then().statusCode(202).extract().path("jobId");
        result(stranger, job).body("status", equalTo("FAILED")).body("error.code", equalTo("NOT_FOUND"));
        history(owner, id).body("total", equalTo(0));
        as(owner).body("{\"type\":\"ML_SCENARIO\",\"payload\":{\"scenarioIds\":[" + id + "],\"admin\":true}}").when()
                .post("/api/v1/jobs").then().statusCode(400).body("details[0].field", equalTo("admin"));
    }

    /** Starts a schedule now and waits for its job. */
    private ValidatableResponse scheduled(String token, String body) {
        int schedule = as(token).body(body).when().post("/api/v1/schedules").then().statusCode(201).extract().path("id");
        schedules.run(schedule);
        return result(token, as(token).when().get("/api/v1/jobs").then().extract()
                .path("items.find { it.correlationId == 'schedule-" + schedule + "' }.jobId"));
    }

    /** GSM7.3: what was deleted since is left out, and the job says so. */
    @Test
    void aScheduleRunsScenarios() {
        int good = scenario(owner);
        int deleted = scenario(owner);
        String nightly = ScheduleExamples.CREATE_SCENARIOS.replace("[5,6]", "[" + deleted + "," + good + "]");
        as(owner).when().delete(SCENARIOS + "/" + deleted).then().statusCode(204);
        scheduled(owner, nightly).body("status", equalTo("COMPLETED"))
                .body("result.runs.status", contains("FAILED", "COMPLETED"))
                .body("result.runs[0].error.message", equalTo("Scenario not found: " + deleted));
        history(owner, good).body("items.userId", contains(users.get("runs-owner")))
                .body("items.revision", contains("LATEST"));
        as(owner).body(nightly.replace("LATEST", "OLD")).when().post("/api/v1/schedules").then().statusCode(400);
    }

    @Test
    void aScheduleComparesWithTheReferences() {
        scheduled(member, ScheduleExamples.CREATE_REGRESSION).body("status", equalTo("FAILED"))
                .body("error.message", equalTo("No scenario has a reference run"));
        int id = scenario(owner);
        int reference = result(owner, run(owner, id, "{}")).extract().path("result.runs[0].runId");
        scenarios.setReference("runs-owner", false, id, reference);
        scheduled(member, ScheduleExamples.CREATE_REGRESSION).body("result.passed", equalTo(true))
                .body("result.runs.scenarioId", contains(id)).body("result.runs[0].comparison.runA", equalTo(reference));
        pipeline("{\"steps\":[{\"kind\":\"RPN\",\"operation\":\"mean\"}]}");
        scheduled(owner, ScheduleExamples.CREATE_REGRESSION).body("status", equalTo("COMPLETED"))
                .body("result.passed", equalTo(false)).body("result.runs[0].comparison.changed", contains("program"))
                .body("result.runs[0].comparison.differences[0].path", equalTo("outputs[0].type"));
    }

    private static int completed(String token, int scenario, String body) {
        return result(token, run(token, scenario, body)).body("status", equalTo("COMPLETED")).extract()
                .path("result.runs[0].runId");
    }

    @Test
    void compareAndReference() {
        int id = scenario(member);
        String one = SCENARIOS + "/" + id;
        int first = completed(member, id, "{}");
        int second = completed(owner, id, "{}");
        as(owner).when().get(one + "/runs/" + first + "/compare/" + second).then().statusCode(200)
                .body("equal", equalTo(true)).body("changed", hasSize(0)).body("tolerance", equalTo(1.0E-9f));
        as(member).body(ScenarioExamples.UPDATE.replace("\"projectId\":4", "\"projectId\":" + project)
                .replace("\"cutoff\":0.3", "\"cutoff\":0.1")).when().put(one).then().statusCode(200);
        int third = completed(member, id, "{}");
        String compare = one + "/runs/" + first + "/compare/" + third;
        as(owner).when().get(compare).then().statusCode(200).body("equal", equalTo(false))
                .body("changed", contains("config")).body("differences[0].path", startsWith("outputs[0].value"));
        as(owner).when().get(compare + "?tolerance=1000").then().statusCode(200).body("equal", equalTo(true));
        for (String wrong : List.of("-1", "NaN", "Infinity")) {
            as(owner).when().get(compare + "?tolerance=" + wrong).then().statusCode(400);
        }
        as(owner).when().get(one + "/runs/" + first + "/compare/999999999").then().statusCode(404);

        String golden = "{\"runId\":" + first + "}";
        as(owner).body(golden).when().put(one + "/golden").then().statusCode(403);
        as(member).body("{\"runId\":999999999}").when().put(one + "/golden").then().statusCode(400)
                .body("details[0].field", equalTo("runId"));
        as(member).body("{}").when().put(one + "/golden").then().statusCode(400);
        as(owner).when().post(SCENARIOS + "/golden/runs").then().statusCode(409)
                .body("message", equalTo("No scenario has a reference run"));
        as(member).body(golden).when().put(one + "/golden").then().statusCode(200).body("golden", equalTo(true))
                .body("goldenRunId", equalTo(first));

        result(owner, regression(owner, id, ScenarioExamples.REGRESSION)).body("result.passed", equalTo(false))
                .body("result.runs[0].comparison.runA", equalTo(first))
                .body("result.runs[0].comparison.changed", contains("config"));
        result(owner, regression(owner, id, "{\"tolerance\":1000}")).body("result.passed", equalTo(true));
        as(owner).body("{\"tolerance\":-1}").when().post(SCENARIOS + "/golden/runs").then().statusCode(400);
    }

    private static String regression(String token, int scenario, String body) {
        return as(token).body(body).when().post(SCENARIOS + "/golden/runs").then().statusCode(202)
                .body("job.type", equalTo("SCENARIO_REGRESSION")).body("accepted", contains(scenario))
                .body("skipped", hasSize(0)).header("Location", containsString("/jobs/")).extract().path("job.jobId");
    }

    /** The fingerprint tells whether the data was the same. */
    @Test
    void theDataHasAFingerprint() {
        String signal = as(member).body("{\"expression\":\"save\",\"inputs\":[{\"type\":\"SIGNAL\",\"value\":"
                + "[0.0,0.7,1.0,0.7,0.0,-0.7,-1.0,-0.7]}]}").when().post("/api/v1/stack/evaluate").then().statusCode(200)
                .extract().path("saved[0]");
        int id = create(member, "{\"name\":\"stored\",\"projectId\":" + project + ",\"config\":{\"cutoff\":0.2},"
                + "\"data\":[{\"ref\":\"" + signal + "\"}]}");
        result(member, run(member, id, "{}"));
        result(owner, run(owner, id, "{}")).body("status", equalTo("COMPLETED")); // lent by the member
        List<String> prints = history(owner, id).body("items.data.ref.flatten()", contains(signal, signal)).extract()
                .path("items.data.sha256.flatten()");
        assertEquals(prints.get(0), prints.get(1));
        as(member).when().delete("/api/v1/signals/" + signal.substring("signal:".length())).then().statusCode(204);
        as(member).when().post(SCENARIOS + "/" + id + "/runs").then().statusCode(409)
                .body("details.field", contains(signal));
    }
}
