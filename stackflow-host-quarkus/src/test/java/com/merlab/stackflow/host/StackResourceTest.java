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
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.stack.StackExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@code /stack} (E2.5) with the real MerLabCore. */
@QuarkusTest
class StackResourceTest {

    private static final String EVALUATE = "/api/v1/stack/evaluate";
    private static final String SESSIONS = "/api/v1/stack/sessions";

    private static RequestSpecification json() {
        return TestAuth.given().contentType(ContentType.JSON);
    }

    private static ValidatableResponse evaluate(String body) {
        return json().body(body).when().post(EVALUATE).then();
    }

    /** An ADMIN sees the signals of everybody, and may calculate with them; an ANALYST only with their own. */
    @Test
    void anAdminTakesTheSignalOfAnother() {
        TestUser.with("stack-owner", List.of("ANALYST"), owner -> {
            String ref = as(owner).body("{\"expression\":\"x save\",\"variables\":{\"x\":{\"type\":\"SIGNAL\","
                    + "\"value\":[1,2,6]}}}").when().post(EVALUATE).then().statusCode(200).extract().path("saved[0]");
            String mean = "{\"expression\":\"mean\",\"inputs\":[{\"type\":\"SIGNAL\",\"ref\":\"" + ref + "\"}]}";
            TestUser.with("stack-admin", List.of("ADMIN"), token -> as(token).body(mean).when().post(EVALUATE).then()
                    .statusCode(200).body("stack[0].value", equalTo(3.0f)));
            TestUser.with("stack-stranger", List.of("ANALYST"), token -> as(token).body(mean).when().post(EVALUATE)
                    .then().statusCode(404));
            as(owner).when().delete("/api/v1/signals/" + ref.substring("signal:".length())).then().statusCode(204);
        });
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    /** The answers in Swagger are the ones the server really gives. */
    @Test
    void theExamplesWork() {
        for (Map.Entry<String, String> example : Map.of(StackExamples.EVALUATE_DUP, StackExamples.RESULT_DUP,
                StackExamples.EVALUATE_VARIABLES, StackExamples.RESULT_VARIABLES,
                StackExamples.EVALUATE_FFT, StackExamples.RESULT_FFT).entrySet()) {
            String answer = evaluate(example.getKey()).statusCode(200).extract().asString();
            assertEquals(JsonPath.from(example.getValue()).getMap("$").toString(),
                    JsonPath.from(answer).getMap("$").toString());
        }
        evaluate(StackExamples.EVALUATE_SINE).statusCode(200).body("stack[0].value", hasSize(8))
                .body("stack[0].value[2]", equalTo(1.0f)).body("stack[0].value[6]", equalTo(-1.0f));
        evaluate(StackExamples.EVALUATE_PRICES).statusCode(200).body("stack[0].type", equalTo("SIGNAL"))
                .body("stack[0].value", hasSize(8)).body("$", not(hasKey("plots")));
        evaluate(StackExamples.EVALUATE_PLOT).statusCode(200).body("plots.meta.title", contains("Prices", "Smoothed"))
                .body("plots[0].value[7]", equalTo(106.3f)).body("stack", hasSize(2));
    }

    /** The last five changes are -0.6, 1.3, 0.9, -0.8 and 2.1: together 2.9 of 5.7. */
    @Test
    void anIndicator() {
        double rsi = evaluate(StackExamples.EVALUATE_RSI).statusCode(200).extract().jsonPath().getDouble("stack[0].value");
        assertEquals(50 + 50 * 2.9 / 5.7, rsi, 1e-3);
    }

    @Test
    void wrongExpressionsSayWhy() {
        evaluate("{\"expression\":\"2 3 plus\"}").statusCode(400).body("details[0].field", equalTo("expression"))
                .body("details[0].message", equalTo("Token 3, plus is no operation, variable or number"));
        evaluate("{\"expression\":\"2 'x' +\"}").statusCode(400)
                .body("details[0].message", equalTo("Token 3, +: does not work with SCALAR, TEXT"));
        evaluate("{\"expression\":\" \"}").statusCode(400).body("details[0].field", containsString("expression"));
        evaluate("{\"expression\":\"fft\",\"inputs\":[{\"type\":\"SIGNAL\",\"value\":\"abc\"}]}").statusCode(400)
                .body("details[0].field", equalTo("inputs[0].value"));
        evaluate("{\"expression\":\"mean\",\"variables\":{\"mean\":{\"type\":\"SCALAR\",\"value\":1}}}").statusCode(400)
                .body("details[0].field", equalTo("variables"));
        evaluate("{\"expression\":\"fft\",\"inputs\":[{\"type\":\"SIGNAL\",\"ref\":\"signal:999999\"}]}")
                .statusCode(404).body("code", equalTo("NOT_FOUND"));
        // a token whose user does not exist (any more); SaveSignalTest has a real user
        evaluate("{\"expression\":\"gsin save\"}").statusCode(404).body("message", equalTo("User not found: test-admin"));
    }

    @Test
    void theLifeOfASession() {
        String id = TestAuth.given().when().post(SESSIONS).then().statusCode(201).body("depth", equalTo(0))
                .body("maxDepth", equalTo(256)).body("$", not(hasKey("top"))).extract().path("id");
        String session = SESSIONS + "/" + id;
        json().body(StackExamples.PUSH).when().post(session + "/push").then().statusCode(200)
                .body("depth", equalTo(2)).body("top.value", equalTo(3.0f));
        json().body("{\"token\":\"smooth\"}").when().post(session + "/apply").then().statusCode(400)
                .body("details[0].message", equalTo("there is no operation smooth"));
        json().body("{\"token\":\"movavg\",\"params\":{\"window\":3}}").when().post(session + "/apply").then().statusCode(400)
                .body("details[0].field", equalTo("params"));
        json().body("{\"token\":\"fft\"}").when().post(session + "/apply").then().statusCode(409)
                .body("message", equalTo("fft: does not work with SCALAR"));
        TestAuth.given().when().get(session + "/snapshot").then().statusCode(200).body("sessionId", equalTo(id))
                .body("elements.type", contains("SIGNAL", "SCALAR"));

        List<Number> smoothed = json().body(StackExamples.APPLY).when().post(session + "/apply").then().statusCode(200)
                .body("depth", equalTo(1)).extract().path("top.value");
        List<Number> documented = JsonPath.from(StackExamples.SESSION_APPLIED).getList("top.value");
        for (int i = 0; i < documented.size(); i++) {
            assertEquals(documented.get(i).doubleValue(), smoothed.get(i).doubleValue(), 0.0051, "value " + i);
        }
        TestAuth.given().when().get(session).then().statusCode(200).body("depth", equalTo(1));
        json().body(StackExamples.APPLY).when().post(session + "/apply").then().statusCode(409)
                .body("message", equalTo("movavg: needs 2 elements, the stack has 1"));
        TestAuth.given().when().post(session + "/pop").then().statusCode(200).body("depth", equalTo(0));
        TestAuth.given().when().post(session + "/pop").then().statusCode(409).body("message", equalTo("The stack is empty"));
        TestAuth.given().when().delete(session).then().statusCode(204);
        TestAuth.given().when().get(session).then().statusCode(404).body("code", equalTo("NOT_FOUND"));
        TestAuth.given().when().delete(session).then().statusCode(404);
    }

    @Test
    void onlyAnalystsCalculate() {
        TestAuth.givenAs("VIEWER").contentType(ContentType.JSON).body(StackExamples.EVALUATE_SINE).when().post(EVALUATE)
                .then().statusCode(403);
        TestAuth.givenAs("VIEWER").when().post(SESSIONS).then().statusCode(403);
        RestAssured.given().when().post(SESSIONS).then().statusCode(401);
    }

    @Test
    void swaggerShowsItWithExamplesButWithoutAnId() {
        String path = "paths.'/stackflow/api/v1/stack";
        ValidatableResponse document = RestAssured.given().queryParam("format", "json").when().get("/q/openapi").then()
                .statusCode(200).body(path + "/evaluate'.post.tags", contains("Stack"))
                .body(path + "/evaluate'.post.requestBody.content.'application/json'.examples.variables.value.expression",
                        equalTo("a b + mean"))
                .body(path + "/sessions'.post", not(hasKey("requestBody")));
        for (String call : List.of("/sessions/{id}'.delete", "/sessions/{id}/pop'.post", "/sessions/{id}/apply'.post")) {
            document.body(path + call + ".parameters[0]", not(hasKey("example")));
        }
    }
}
