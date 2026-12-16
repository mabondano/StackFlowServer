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
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;

import com.merlab.stackflow.contract.model.ModelExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /models} (H1.2) in the running application, with its owner and another user. */
@QuarkusTest
class ModelResourceTest {

    private static final String MODELS = "/api/v1/models";
    private static final String FILES = "/api/v1/files";
    private static final String USERS = "/api/v1/users";
    private static final String PASSWORD = "Model-Test-2026";
    private static final String K_MEANS = "com.merlab.signals.ml.KMeansProcessor2";

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String other;
    private int model;
    private String file;

    @BeforeEach
    void createAModelAndAFile() {
        owner = login("model-owner", "ANALYST");
        other = login("model-other", "ANALYST");
        model = as(owner).body(ModelExamples.CREATE).when().post(MODELS).then().statusCode(201).body("status",
                equalTo("CREATED")).extract().path("id");
        file = RestAssured.given().header("Authorization", "Bearer " + owner)
                .multiPart("file", "weights.json", "{\"k\":3}".getBytes(), "application/json").when().post(FILES).then()
                .statusCode(201).extract().path("id");
    }

    @AfterEach
    void deleteEverything() {
        TestAuth.given().when().delete(MODELS + "/" + model);
        TestAuth.given().when().delete(FILES + "/" + file);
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

    private String attachment() {
        return ModelExamples.ATTACH.replace("\"7\"", "\"" + file + "\"");
    }

    @Test
    void aModelIsChangedAndDeleted() {
        String path = MODELS + "/" + model;
        as(owner).when().get(MODELS).then().statusCode(200).body("id", contains(model)).body("[0]", not(hasKey("version")))
                .body("[0]", not(hasKey("metrics")));
        as(owner).body(ModelExamples.UPDATE.replace(K_MEANS, K_MEANS.toUpperCase())).when().put(path).then().statusCode(200)
                .body("name", equalTo("EURUSD regimes, hourly"), "algorithm", equalTo(K_MEANS));
        as(owner).body(ModelExamples.CREATE_MODELFORGE).when().put(path).then().statusCode(409);
        as(owner).body(attachment()).when().post(path + "/files").then().statusCode(201);
        as(owner).when().delete(path).then().statusCode(204);
        as(owner).when().get(path).then().statusCode(404);
        as(owner).when().get(FILES + "/" + file).then().statusCode(200);
    }

    @Test
    void itsFilesAreDownloadedAndGoWithTheStoredFile() {
        String path = MODELS + "/" + model + "/files";
        as(owner).body(attachment()).when().post(path).then().statusCode(201).body("modelId", equalTo(model), "fileId",
                equalTo(file), "sizeBytes", equalTo(7)).body("$", not(hasKey("version")));
        as(owner).when().get(path).then().statusCode(200).body("format", contains("json"));
        as(owner).when().get(path + "/" + file).then().statusCode(200).header("Content-Disposition",
                containsString("weights.json")).body("k", equalTo(3));
        as(owner).when().get(path + "/999999").then().statusCode(404);
        as(owner).body(attachment().replace("}", ",\"version\":1}")).when().post(path).then().statusCode(400)
                .body("details[0].field", equalTo("version"));
        as(owner).body(ModelExamples.ATTACH.replace("\"7\"", "\"x\"")).when().post(path).then().statusCode(400)
                .body("details[0].field", equalTo("fileId"));
        as(owner).when().delete(FILES + "/" + file).then().statusCode(204);
        as(owner).when().get(path).then().statusCode(200).body("size()", equalTo(0));
    }

    @Test
    void onlyItsOwnerAndAnAdminSeeIt() {
        String path = MODELS + "/" + model;
        as(other).when().get(MODELS).then().statusCode(200).body("size()", equalTo(0));
        as(other).when().get(path).then().statusCode(404);
        as(other).body(ModelExamples.UPDATE).when().put(path).then().statusCode(404);
        as(other).when().delete(path).then().statusCode(404);
        as(other).when().get(path + "/files").then().statusCode(404);
        int own = as(other).body(ModelExamples.CREATE_MODELFORGE).when().post(MODELS).then().statusCode(201).extract()
                .path("id");
        as(other).body(attachment()).when().post(MODELS + "/" + own + "/files").then().statusCode(400)
                .body("details[0].field", equalTo("fileId"));
        as(other).when().delete(MODELS + "/" + own).then().statusCode(204);
        TestAuth.given().when().get(MODELS).then().statusCode(200).body("id", hasItem(model));
        as(login("model-viewer", "VIEWER")).when().get(MODELS).then().statusCode(403);
        RestAssured.given().when().get(MODELS).then().statusCode(401);
    }

    @Test
    void theAlgorithmMustBeOneOfMerLabCore() {
        as(owner).body(ModelExamples.CREATE.replace(K_MEANS, "kmeans")).when().post(MODELS).then().statusCode(400)
                .body("details[0].field", equalTo("algorithm"));
        as(owner).body(ModelExamples.CREATE.replace("MERLABCORE", "OTHER")).when().post(MODELS).then().statusCode(400);
    }
}
