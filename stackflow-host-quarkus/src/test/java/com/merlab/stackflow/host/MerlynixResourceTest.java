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

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;

import com.merlab.stackflow.contract.merlynix.MerlynixExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /merlynix} (N2.3) with the real database and MerLabCore. */
@QuarkusTest
class MerlynixResourceTest {

    private static final String USERS = "/api/v1/users";
    private static final String PROGRAMS = "/api/v1/merlynix/programs";
    private static final String RUN = "/api/v1/merlynix/run";

    private final List<Integer> users = new ArrayList<>();
    private final List<Integer> programs = new ArrayList<>();
    private String owner;
    private String other;

    @BeforeEach
    void logIn() {
        owner = login("merlynix-owner");
        other = login("merlynix-other");
    }

    @AfterEach
    void deleteThem() {
        programs.forEach(id -> TestAuth.given().when().delete(PROGRAMS + "/" + id));
        users.forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
    }

    private String login(String name) {
        String login = "{\"username\":\"" + name + "\",\"password\":\"Merlynix-Test-2026\"";
        users.add(TestAuth.given().contentType(ContentType.JSON).body(login + ",\"email\":\"" + name
                + "@merlab.local\",\"roles\":[\"ANALYST\"]}").when().post(USERS).then().statusCode(201)
                .extract().path("id"));
        return RestAssured.given().contentType(ContentType.JSON).body(login + "}").when().post("/api/v1/auth/login")
                .then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private int create(String token, String body) {
        int id = as(token).body(body).when().post(PROGRAMS).then().statusCode(201).extract().path("id");
        programs.add(id);
        return id;
    }

    private ValidatableResponse run(String body) {
        return as(owner).body(body).when().post(RUN).then();
    }

    private static String code(String code) {
        return "{\"code\":\"" + code.replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }

    @Test
    void aProgramIsSavedChangedAndDeleted() {
        int id = create(owner, MerlynixExamples.CREATE);
        as(other).when().get(PROGRAMS + "/" + id).then().statusCode(200).body("name", equalTo("two_means"))
                .body("inputs", contains("price")).body("params.name", contains("fast", "slow"))
                .body("params.required", contains(false, false)).body("outputs", equalTo(1))
                .body("createdBy", equalTo(users.get(0)));
        as(other).when().get(PROGRAMS + "?limit=200").then().statusCode(200).body("items.id", hasItem(id));
        as(other).body(MerlynixExamples.CREATE).when().post(PROGRAMS).then().statusCode(409)
                .body("message", containsString("/merlynix/programs/" + id));
        as(other).body(MerlynixExamples.UPDATE).when().put(PROGRAMS + "/" + id).then().statusCode(403);
        as(other).when().delete(PROGRAMS + "/" + id).then().statusCode(403);

        as(owner).body(MerlynixExamples.UPDATE).when().put(PROGRAMS + "/" + id).then().statusCode(200)
                .body("name", equalTo("averages")).body("functions.operation",
                        contains("averages.smooth", "averages.distance")).body("outputs", equalTo(0));
        as(owner).when().delete(PROGRAMS + "/" + id).then().statusCode(204);
        as(owner).when().get(PROGRAMS + "/" + id).then().statusCode(404);
    }

    @Test
    void aWrongProgramIsNotSaved() {
        as(owner).body("{\"name\":\"bad\"," + code("pipeline bad\n  input: price\n  a = movavg(price 5)\nend").substring(1)
                + "}").when().post(PROGRAMS).then().statusCode(400).body("details[0].field", equalTo("code"))
                .body("details[0].message", containsString("line 3, column 20: unexpected 5"));
    }

    @Test
    void theExamplesRun() {
        run(MerlynixExamples.RUN).statusCode(200).body("outputs", hasSize(1)).body("outputs[0].type", equalTo("SCALAR"))
                .body("alerts.message", contains("The fast mean goes above"));
        // last 1.0890; the means of the last 2 to 5 prices are 1.08845, 1.0883333, 1.0881 and 1.08784
        run(MerlynixExamples.RUN_LOOP).statusCode(200).body("outputs[0].value", equalTo(5.0f))
                .body("outputs[1].value.toDouble()", closeTo(1.0890 - 1.08784, 1e-6)).body("alerts", hasSize(0));
        run(MerlynixExamples.RUN_ALGORITHM).statusCode(200).body("outputs[0].value", hasSize(5));
    }

    @Test
    void aSavedProgramRunsHereAndInAPipeline() {
        int id = create(owner, MerlynixExamples.CREATE);
        String input = "\"stackSnapshot\":[{\"type\":\"SIGNAL\",\"value\":[5,4,3,2,1,9]}]}";
        run("{\"programId\":" + id + ",\"config\":{\"fast\":2,\"slow\":4}," + input.replace("stackSnapshot", "inputs"))
                .statusCode(200).body("outputs[0].value.toDouble()", closeTo(5.0 - 3.75, 1e-9));

        int project = as(owner).body("{\"name\":\"merlynix-test\"}").when().post("/api/v1/projects").then()
                .statusCode(201).extract().path("id");
        String pipeline = "/api/v1/projects/" + project + "/pipeline";
        String step = "{\"steps\":[{\"kind\":\"MERLYNIX\",\"operation\":\"program:" + id + "\"}]}";
        as(owner).body(step).when().put(pipeline).then().statusCode(200)
                .body("steps[0].params.code", containsString("pipeline two_means"));
        as(owner).body(step.replace(":" + id, ":99999999")).when().put(pipeline).then().statusCode(400)
                .body("details[0].field", equalTo("steps[0].operation"));
        as(owner).when().delete("/api/v1/projects/" + project).then().statusCode(204);
    }

    @Test
    void functionsAreOperations() {
        int id = create(owner, MerlynixExamples.CREATE_FUNCTIONS);
        as(other).when().get("/api/v1/operations?source=MERLYNIX&q=averages").then().statusCode(200)
                .body("items.token", contains("averages.smooth", "averages.distance"))
                .body("items[0].arity", equalTo(2)).body("items[0].example", equalTo("x n averages.smooth"));
        as(other).when().get("/api/v1/operations/averages.smooth").then().statusCode(200)
                .body("category", equalTo("Merlynix"));
        String signal = "{\"type\":\"SIGNAL\",\"value\":[1,2,3,4,5,9]}";
        // means of 2: 1.5 2.5 3.5 4.5 7; again: 2 3 4 5.75
        as(other).body("{\"expression\":\"x 2 averages.smooth last\",\"variables\":{\"x\":" + signal + "}}").when()
                .post("/api/v1/stack/evaluate").then().statusCode(200)
                .body("stack[0].value.toDouble()", closeTo(5.75, 1e-9));
        as(other).body("{\"inputs\":[" + signal + ",{\"type\":\"SCALAR\",\"value\":2}]}").when()
                .post("/api/v1/operations/averages.distance/execute").then().statusCode(200)
                .body("outputs[0].value.toDouble()", closeTo(9 - 5.75, 1e-9));
        run(code("pipeline p\n  input: x\n  output: 2 * averages.distance(x, 2)\nend") + ",\"inputs\":[" + signal + "]}")
                .statusCode(200).body("outputs[0].value.toDouble()", closeTo(6.5, 1e-9));
        run(code("pipeline p\n  input: x\n  output: averages.distance(x)\nend") + "}").statusCode(400)
                .body("details[0].message", containsString("averages.distance takes 2 values, not 1"));
        run(code("pipeline p\n  input: x\n  output: averages.smooth(x, x)\nend") + ",\"inputs\":[" + signal + "]}")
                .statusCode(409).body("message", containsString("line 3: averages.smooth, line 2: "));

        as(owner).when().delete(PROGRAMS + "/" + id).then().statusCode(204);
        as(other).when().get("/api/v1/operations/averages.smooth").then().statusCode(404);
        TestAuth.given().when().get("/api/v1/history?entity=MERLYNIX&limit=2").then().statusCode(200)
                .body("items.action", contains("DELETE", "CREATE"));
    }

    @Test
    void functionsThatCallEachOtherEnd() {
        int first = create(owner, "{\"name\":\"mlnx_a\"," + code("function f(x)\n  return x\nend").substring(1) + "}");
        create(owner, "{\"name\":\"mlnx_b\"," + code("function f(x)\n  return mlnx_a.f(x)\nend").substring(1) + "}");
        as(owner).body("{\"name\":\"mlnx_a\"," + code("function f(x)\n  return mlnx_b.f(x)\nend").substring(1) + "}")
                .when().put(PROGRAMS + "/" + first).then().statusCode(200);
        as(owner).body("{\"expression\":\"1 mlnx_a.f\"}").when().post("/api/v1/stack/evaluate").then().statusCode(409)
                .body("message", containsString("call each other without end"));
    }

    @Test
    void problemsOfARun() {
        run("{}").statusCode(400);
        run("{\"programId\":99999999}").statusCode(404);
        run(code("pipeline p\n  param n\n  output: n\nend") + "}").statusCode(409)
                .body("details[0].field", equalTo("config.n"));
        run(code("pipeline p\n  input: x\n  output: x\nend") + "}").statusCode(409);
        run(code("pipeline p\n  input: x\n  output: if x > 5 then 1 else 0\nend")
                + ",\"inputs\":[{\"type\":\"SIGNAL\",\"value\":[1,2]}]}").statusCode(422)
                .body("message", containsString("line 3: x must be a number, not a SIGNAL of 2 values"));
        run(code("pipeline p\n  while true\n    a = 1\n  end\nend") + "}").statusCode(422)
                .body("message", containsString("more than 10000 rounds"));
        run(code("function f(a)\n  return a\nend") + "}").statusCode(409);
        RestAssured.given().contentType(ContentType.JSON).body("{}").when().post(RUN).then().statusCode(401);
    }
}
