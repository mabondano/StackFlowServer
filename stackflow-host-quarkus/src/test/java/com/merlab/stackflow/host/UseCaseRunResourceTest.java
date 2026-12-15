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
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.usecase.UseCaseExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /usecases/{id}/runs} (GSM11.4): the examples of trading and audio with real projects and scenarios. */
@QuarkusTest
class UseCaseRunResourceTest {

    private static final String API = "/api/v1";
    private static final String PASSWORD = "Use-Case-Test-2026";
    private static final String PRICES = "[1.10,1.11,1.12,1.10,1.09,1.11,1.13,1.14]";

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String other;
    private String admin;
    private int project;

    @BeforeEach
    void createUsersAndAProject() {
        owner = login("usecase-trader", "ANALYST");
        other = login("usecase-other", "ANALYST");
        admin = login("usecase-root", "ADMIN");
        project = created("/projects", "{\"name\":\"usecase-averages\"}");
        pipeline("window movavg");
    }

    @AfterEach
    void deleteEverything() {
        List<Integer> signals = as(owner).when().get(API + "/signals?limit=50").then().extract().path("items.id");
        signals.forEach(id -> as(owner).when().delete(API + "/signals/" + id));
        as(admin).when().delete(API + "/projects/" + project);
        users.values().forEach(id -> TestAuth.given().when().delete(API + "/users/" + id).then().statusCode(204));
    }

    private String login(String name, String role) {
        users.put(name, TestAuth.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"email\":\"" + name + "@merlab.local\",\"password\":\"" + PASSWORD
                        + "\",\"roles\":[\"" + role + "\"]}")
                .when().post(API + "/users").then().statusCode(201).extract().path("id"));
        return RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post(API + "/auth/login").then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private int created(String path, String body) {
        return as(owner).body(body).when().post(API + path).then().statusCode(201).extract().path("id");
    }

    private void pipeline(String operation) {
        as(owner).body("{\"steps\":[{\"kind\":\"RPN\",\"operation\":\"" + operation + "\"}]}")
                .when().put(API + "/projects/" + project + "/pipeline").then().statusCode(200);
    }

    private int scenario(int window) {
        return created("/scenarios", "{\"name\":\"average " + window + "\",\"projectId\":" + project + ",\"config\":{"
                + "\"window\":" + window + "},\"stackSnapshot\":[{\"type\":\"SIGNAL\",\"value\":" + PRICES + "}]}");
    }

    private static String runs(int useCase) {
        return API + "/usecases/" + useCase + "/runs";
    }

    /** Runs it to its end. */
    private ValidatableResponse run(int useCase) throws InterruptedException {
        String job = as(owner).when().post(runs(useCase)).then().statusCode(202).body("type", equalTo("ML_USE_CASE"))
                .header("Location", notNullValue()).extract().path("jobId");
        for (int i = 0; i < 200; i++) {
            JsonPath page = as(owner).when().get(runs(useCase)).then().statusCode(200).extract().jsonPath();
            if (job.equals(page.getString("items[0].jobId")) && page.getString("items[0].finishedAt") != null) {
                return as(owner).when().get(runs(useCase) + "/" + page.getLong("items[0].id")).then().statusCode(200);
            }
            Thread.sleep(50);
        }
        throw new AssertionError("The run did not end");
    }

    /** DISENO_GSM §7: two averages, the difference between them, and whether they are the same. */
    @Test
    void theExampleOfTrading() throws Exception {
        int fast = scenario(2);
        int useCase = created("/usecases", UseCaseExamples.CREATE_TRADING.replace("\"id\":6}", "\"id\":" + fast + "}")
                .replace("\"id\":7}", "\"id\":" + scenario(4) + "}"));
        ValidatableResponse run = run(useCase).body("status", equalTo("COMPLETED")).body("output", equalTo("difference"))
                .body("userId", equalTo(users.get("usecase-trader")))
                .body("steps.status", contains("COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED"))
                .body("steps[2].outputs", hasSize(1)).body("steps[2].outputs[0].type", equalTo("SIGNAL"))
                .body("steps[3].comparison.equal", equalTo(false)).body("steps[3]", not(hasKey("outputs")));
        JsonPath json = run.extract().jsonPath();
        List<Float> a = json.getList("steps[0].outputs[0].value", Float.class);
        List<Float> b = json.getList("steps[1].outputs[0].value", Float.class);
        List<Float> difference = json.getList("steps[2].outputs[0].value", Float.class);
        assertEquals(8, difference.size());
        for (int i = 0; i < difference.size(); i++) {
            assertEquals(a.get(i) - b.get(i), difference.get(i), 1e-5);
        }
        // the scenario has the run in its own history
        as(owner).when().get(API + "/scenarios/" + fast + "/runs").then().statusCode(200)
                .body("items.id", contains(json.getInt("steps[0].scenarioRunId")));
    }

    /** DISENO_GSM §7: a scenario, a project with its result, and what is stored. */
    @Test
    void theExampleOfAudio() throws Exception {
        int clean = scenario(2);
        pipeline("fft");
        int useCase = created("/usecases", UseCaseExamples.CREATE_AUDIO.replace("\"id\":5}", "\"id\":" + clean + "}")
                .replace("\"id\":4,", "\"id\":" + project + ","));
        pipeline("norm"); // the step keeps its version
        JsonPath run = run(useCase).body("status", equalTo("COMPLETED")).body("output", equalTo("spectrum"))
                .body("steps[1].step.pipelineVersion", equalTo(2))
                .body("steps[1].outputs[0].type", equalTo("COMPLEX_VECTOR"))
                .body("steps[2].saved", hasSize(1)).extract().jsonPath();
        assertEquals(run.<Object>get("steps[0].outputs"), run.get("steps[2].outputs"), "SAVE leaves it on the stack");
        String saved = run.getString("steps[2].saved[0]");
        as(owner).when().get(API + "/signals/" + saved.substring("signal:".length())).then().statusCode(200)
                .body("name", equalTo("Clean voice"));
    }

    @Test
    void aFailureIsShown() throws Exception {
        int useCase = created("/usecases", UseCaseExamples.CREATE_STEPS.replace("\"norm\"", "\"+\""));
        run(useCase).body("status", equalTo("FAILED")).body("error.message", startsWith("Step normalized: "))
                .body("steps.status", contains("COMPLETED", "COMPLETED", "FAILED", "SKIPPED"))
                .body("steps[2].error.code", notNullValue()).body("steps[0].outputs", hasSize(1));
        as(owner).when().get(runs(useCase)).then().body("total", equalTo(1)).body("items[0].steps", hasSize(4))
                .body("items[0].steps[0]", not(hasKey("outputs")));
    }

    @Test
    void whoMayRunIt() throws Exception {
        int useCase = created("/usecases", UseCaseExamples.CREATE_STEPS);
        int run = run(useCase).extract().path("id");
        for (String path : List.of(runs(useCase), runs(useCase) + "/" + run)) {
            as(other).when().get(path).then().statusCode(404);
            as(admin).when().get(path).then().statusCode(200);
            TestAuth.givenAs("VIEWER").when().get(path).then().statusCode(403);
        }
        as(other).when().post(runs(useCase)).then().statusCode(404);
        as(admin).when().post(runs(useCase)).then().statusCode(202).header("Location", startsWith("http"));
        as(owner).when().get(runs(useCase) + "/" + (run + 1_000_000)).then().statusCode(404)
                .body("message", endsWith("has no run " + (run + 1_000_000)));
        as(owner).when().get(runs(useCase) + "?limit=0").then().statusCode(400);
        int draft = created("/usecases", UseCaseExamples.CREATE_IDEA);
        as(owner).when().post(runs(draft)).then().statusCode(409).body("details.field", contains("steps"));
        as(owner).when().get(runs(draft)).then().body("total", equalTo(0));
    }
}
