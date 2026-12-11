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

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.merlab.stackflow.contract.operation.OperationRequests;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * The common check of E5: every example of {@code POST /operations/{token}/execute} gives the same numbers as MerLabCore
 * called directly, and wrong data gives a clear error.
 */
@QuarkusTest
class OperationParityTest {

    private static final String PATH = "/api/v1/operations/{token}/execute";

    /** Other numbers in each run; MerLabCore has no seed for them. */
    private static final Set<String> RANDOM = Set.of("gnorm", "gnormall");

    /** All but {@code save}, which needs a user of the database: {@code SaveSignalTest}. */
    static Stream<String> calculations() {
        return names().filter(name -> !name.equals("save"));
    }

    static Stream<String> names() {
        return OperationRequests.ALL.stream().map(OperationRequests.Request::name);
    }

    private static OperationRequests.Request request(String name) {
        return OperationRequests.ALL.stream().filter(one -> one.name().equals(name)).findFirst().orElseThrow();
    }

    private static ValidatableResponse execute(String token, String body) {
        return TestAuth.given().contentType(ContentType.JSON).pathParam("token", token).body(body).when().post(PATH).then();
    }

    @ParameterizedTest
    @MethodSource("calculations")
    void sameAsInJava(String name) {
        OperationRequests.Request request = request(name);
        String answer = execute(request.token(), request.body()).statusCode(200).extract().asString();
        Object expected = DirectOperation.run(request);
        if (RANDOM.contains(request.token())) {
            assertEquals(((List<?>) expected).size(), ((List<?>) DirectOperation.answer(answer)).size());
        } else {
            assertEquals(expected, DirectOperation.answer(answer));
        }
    }

    /** Each input once with a kind that no operation takes, and once left out. */
    @ParameterizedTest
    @MethodSource("names")
    void wrongDataGivesAClearError(String name) {
        OperationRequests.Request request = request(name);
        int count = DirectOperation.body(request).get("inputs").size();
        for (int i = 0; i < count; i++) {
            JsonNode body = DirectOperation.body(request);
            ArrayNode inputs = (ArrayNode) body.get("inputs");
            inputs.remove(i);
            inputs.insertObject(i).put("type", "IMAGE").put("value", "iVBORw0KGgo=");
            execute(request.token(), body.toString()).statusCode(400).body("details[0].field", equalTo("inputs"))
                    .body("details[0].message", startsWith(request.token() + ": "));
            inputs.remove(i);
            execute(request.token(), body.toString()).statusCode(400)
                    .body("details[0].message", startsWith(request.token() + " needs " + count + " input"));
        }
    }

    /** DA-010: the client gets all it needs to draw. */
    @Test
    void plotGivesTheTitle() {
        execute("plot", request("plot").body()).statusCode(200).body("outputs[0].meta.title", equalTo("Prices"))
                .body("outputs[0].value.size()", equalTo(8));
    }

    @Test
    void everyOperationOfMerLabCoreHasAnExample() {
        List<String> tokens = TestAuth.given().queryParam("source", "MERLABCORE_RPN").queryParam("limit", 500).when()
                .get("/api/v1/operations").then().statusCode(200).extract().path("items.token");
        assertEquals(new TreeSet<>(tokens), OperationRequests.ALL.stream().map(OperationRequests.Request::token)
                .collect(Collectors.toCollection(TreeSet::new)));
    }

    @Test
    void swaggerShowsThemAll() {
        String examples = "paths.'/stackflow/api/v1/operations/{token}/execute'.post.requestBody.content.'application/json'"
                + ".examples";
        Map<String, Object> shown = RestAssured.given().queryParam("format", "json").when().get("/q/openapi").then()
                .statusCode(200).body(examples + ".fft.value", hasKey("inputs"))
                .body(examples + ".fft.summary", equalTo("fft · Spectrum of a signal"))
                .extract().jsonPath().get(examples);
        assertEquals(names().toList(), List.copyOf(shown.keySet()), "fft first, because the path starts with it");
    }
}
