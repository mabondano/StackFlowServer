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
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.operation.OperationExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.ValidatableResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@code /operations} (E3.2) with the real MerLabCore. */
@QuarkusTest
class OperationResourceTest {

    private static final String PATH = "/api/v1/operations";

    private static void sameJson(String expected, String actual) {
        assertEquals(JsonPath.from(expected).getMap("$"), JsonPath.from(actual).getMap("$"));
    }

    @Test
    void everythingByPages() {
        TestAuth.givenAs("VIEWER").when().get(PATH).then().statusCode(200).body("total", equalTo(348))
                .body("items", hasSize(50)).body("items.token", hasItem("fft"));
        TestAuth.given().queryParam("offset", 345).when().get(PATH).then().statusCode(200).body("items", hasSize(3));
        TestAuth.given().queryParam("offset", 9999).when().get(PATH).then().statusCode(200).body("items", empty());
        TestAuth.given().queryParam("limit", 501).when().get(PATH).then().statusCode(400);
    }

    @Test
    void theFilters() {
        TestAuth.given().queryParam("source", "MERLABCORE_RPN").when().get(PATH).then().body("total", equalTo(41));
        TestAuth.given().queryParam("q", "KMEANS").when().get(PATH).then()
                .body("items.token", hasItem("com.merlab.signals.ml.KMeansProcessor2"));
        TestAuth.given().queryParam("category", "filter").queryParam("q", "").queryParam("source", "").when().get(PATH)
                .then().statusCode(200).body("items.category", everyItem(is("Filter"))).body("items", not(empty()));
        TestAuth.given().queryParam("source", "MATLAB").when().get(PATH).then().statusCode(400)
                .body("details[0].field", equalTo("source"));
    }

    /** The answers in Swagger are the ones the server really gives. */
    @Test
    void theExamplesAreReal() {
        sameJson(OperationExamples.PAGE, TestAuth.given().queryParam("q", "filter").queryParam("source", "MERLABCORE_RPN")
                .queryParam("limit", 2).when().get(PATH).then().statusCode(200).extract().asString());
        sameJson(OperationExamples.FFT,
                TestAuth.given().when().get(PATH + "/fft").then().statusCode(200).extract().asString());
    }

    /** Every token can be used in the path, also the signs. */
    @Test
    void everyTokenIsFound() {
        List<String> tokens = TestAuth.given().queryParam("limit", 500).when().get(PATH).then().extract().path("items.token");
        assertEquals(348, tokens.size());
        for (String token : tokens) {
            TestAuth.given().pathParam("token", token).when().get(PATH + "/{token}").then().statusCode(200)
                    .body("token", equalTo(token));
        }
        TestAuth.given().when().get(PATH + "/smooth").then().statusCode(404)
                .body("message", equalTo("Operation not found: smooth"));
        RestAssured.given().when().get(PATH).then().statusCode(401);
    }

    private static ValidatableResponse execute(String token, String body) {
        return TestAuth.given().contentType(ContentType.JSON).pathParam("token", token).body(body)
                .when().post(PATH + "/{token}/execute").then();
    }

    @Test
    void runsOneOperation() {
        sameJson(OperationExamples.RESULT_FFT,
                execute("fft", OperationExamples.EXECUTE_FFT).statusCode(200).extract().asString());
        sameJson(OperationExamples.RESULT_PLUS,
                execute("+", OperationExamples.EXECUTE_PLUS).statusCode(200).extract().asString());
        execute("/", OperationExamples.EXECUTE_PLUS).statusCode(200).body("outputs[0].value[0]", equalTo(0.1f));
        execute("movavg", OperationExamples.EXECUTE_MOVAVG).statusCode(200).body("outputs[0].value", hasSize(8));
        execute("gsin", "{\"inputs\":[]}").statusCode(200).body("outputs[0].type", equalTo("SIGNAL"));
        execute("plot", "{\"inputs\":[{\"type\":\"TEXT\",\"value\":\"Raw\"},{\"type\":\"SIGNAL\",\"value\":[1,2]}]}")
                .statusCode(200).body("outputs[0].meta.title", equalTo("Raw"));
    }

    @Test
    void refusesWhatItCannotRun() {
        String kMeans = "com.merlab.signals.ml.KMeansProcessor2";
        execute("+", OperationExamples.EXECUTE_FFT).statusCode(400).body("details[0].field", equalTo("inputs"))
                .body("details[0].message", equalTo("+ needs 2 inputs, not 1"));
        execute("fft", "{\"inputs\":[{\"type\":\"SCALAR\",\"value\":1}]}").statusCode(400)
                .body("details[0].message", equalTo("fft: does not work with SCALAR"));
        execute("fft", "{\"inputs\":[{\"type\":\"SIGNAL\",\"value\":[1]}],\"params\":{\"size\":8}}").statusCode(400)
                .body("details[0].field", equalTo("params"));
        execute("fft", "{}").statusCode(400);
        execute("fft", "{\"inputs\":[null]}").statusCode(400);
        execute("fft", "{\"inputs\":[{\"value\":[1]}]}").statusCode(400).body("details[0].field", equalTo("type"));
        execute("smooth", OperationExamples.EXECUTE_FFT).statusCode(404);
        execute("save", OperationExamples.EXECUTE_FFT).statusCode(409).body("code", equalTo("CAPABILITY_NOT_SUPPORTED"));
        execute(kMeans, OperationExamples.EXECUTE_FFT).statusCode(409)
                .body("message", equalTo(JsonPath.from(OperationExamples.ERROR_ALGORITHM).getString("message")));
        TestAuth.givenAs("VIEWER").contentType(ContentType.JSON).body(OperationExamples.EXECUTE_FFT).when()
                .post(PATH + "/fft/execute").then().statusCode(403);
    }

    @Test
    void swaggerShowsIt() {
        String path = "paths.'/stackflow/api/v1/operations";
        RestAssured.given().queryParam("format", "json").when().get("/q/openapi").then().statusCode(200)
                .body(path + "'.get.tags", contains("Operations"))
                .body(path + "/{token}'.get.parameters[0].example", equalTo("fft"))
                .body(path + "/{token}/execute'.post.requestBody.content.'application/json'.examples.fft.value", hasKey("inputs"))
                .body(path + "'.get.responses.'200'.content.'application/json'.examples.filters.value", hasKey("items"));
    }
}
