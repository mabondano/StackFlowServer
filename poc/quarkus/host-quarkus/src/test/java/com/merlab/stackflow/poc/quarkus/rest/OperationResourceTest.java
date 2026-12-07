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
package com.merlab.stackflow.poc.quarkus.rest;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasKey;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.config.JsonConfig;
import io.restassured.http.ContentType;
import io.restassured.path.json.config.JsonPathConfig;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@code @QuarkusTest} of the PoC endpoints (Q0.5): Quarkus starts the application once for the class and the
 * tests call it over HTTP with REST Assured. Request bodies are the same examples Swagger shows.
 */
@QuarkusTest
class OperationResourceTest {

    private static final String API = "/stackflow/api/v1";

    /** REST Assured reads JSON decimals as float by default; the API sends doubles. */
    @BeforeAll
    static void readDecimalsAsDouble() {
        RestAssured.config = RestAssured.config().jsonConfig(
                JsonConfig.jsonConfig().numberReturnType(JsonPathConfig.NumberReturnType.DOUBLE));
    }

    @Test
    void infoNamesTheEngines() {
        given().when().get(API + "/info").then()
                .statusCode(200)
                .body("version", equalTo("2.0.0-SNAPSHOT"))
                .body("engines.merlabcore", equalTo("UP"))
                .body("engines.pegasus", equalTo("NOT_INSTALLED"))
                .body("counts.rpnOperations", equalTo(1))
                .body("$", not(hasKey("buildTime")));
    }

    @Test
    void fftOfASineHasItsEnergyInBinsOneAndSeven() {
        given().contentType(ContentType.JSON).body(OperationResource.EXAMPLE_SINE)
                .when().post(API + "/operations/fft/execute").then()
                .statusCode(200)
                .body("outputs", hasSize(1))
                .body("outputs[0].type", equalTo("COMPLEX_VECTOR"))
                .body("outputs[0].value", hasSize(8))
                .body("outputs[0].value[1][1]", closeTo(-4.0, 1e-3))
                .body("outputs[0].value[7][1]", closeTo(4.0, 1e-3))
                .body("outputs[0].value[0][0]", closeTo(0.0, 1e-9));
    }

    @Test
    void fftOfAnImpulseIsFlat() {
        given().contentType(ContentType.JSON).body(OperationResource.EXAMPLE_IMPULSE)
                .when().post(API + "/operations/fft/execute").then()
                .statusCode(200)
                .body("outputs[0].value[0][0]", closeTo(1.0, 1e-12))
                .body("outputs[0].value[3][0]", closeTo(1.0, 1e-12));
    }

    @Test
    void lengthThreeIsABadRequest() {
        given().contentType(ContentType.JSON).body(OperationResource.EXAMPLE_INVALID)
                .when().post(API + "/operations/fft/execute").then()
                .statusCode(400)
                .body("code", equalTo("BAD_REQUEST"))
                .body("status", equalTo(400))
                .body("message", containsString("got 3"));
    }

    @Test
    void contractValidationRunsInQuarkus() {
        given().contentType(ContentType.JSON)
                .body("{\"inputs\":[{\"type\":\"VECTOR\",\"ref\":\"signal:3\",\"value\":[1.0,2.0]}]}")
                .when().post(API + "/operations/fft/execute").then()
                .statusCode(400)
                .body("code", equalTo("VALIDATION_FAILED"))
                .body("details", hasSize(1))
                .body("details[0].field", endsWith("inputs[0].value"))
                .body("details[0].message", equalTo("exactly one of ref and value must be set"));
    }

    @Test
    void unknownOperationAndUnknownFieldAreRejected() {
        given().contentType(ContentType.JSON).body(OperationResource.EXAMPLE_IMPULSE)
                .when().post(API + "/operations/ifft/execute").then()
                .statusCode(404)
                .body("code", equalTo("NOT_FOUND"));
        given().contentType(ContentType.JSON)
                .body("{\"inputs\":[{\"type\":\"VECTOR\",\"value\":[1.0,0.0]}],\"typo\":1}")
                .when().post(API + "/operations/fft/execute").then()
                .statusCode(400);
    }

    @Test
    void indexPageIsServedLikeInWildFly() {
        given().when().get("/stackflow/").then()
                .statusCode(200)
                .body(containsString("StackFlowServer"))
                .body(containsString("/stackflow/api/v1"));
    }
}
