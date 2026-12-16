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
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.application.ml.ModelService;
import com.merlab.stackflow.contract.model.ModelExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code POST /models/{id}/train} and {@code /predict} (H2.3) with the examples of Swagger and the real MerLabCore. */
@QuarkusTest
class ModelTrainingTest {

    private static final String API = "/api/v1";
    private static final String MODELS = API + "/models/";
    private static final String PASSWORD = "Training-Test-2026";

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private int model;
    private String file;
    private int dataset;

    @Inject
    ModelService models;

    @BeforeEach
    void createAModelAndItsData() throws Exception {
        owner = login("training-owner");
        file = RestAssured.given().header("Authorization", "Bearer " + owner)
                .multiPart("file", "flowers.json", Files.readAllBytes(Path.of("../docs/v2/examples/flowers.json")),
                        "application/json").when().post(API + "/files").then().statusCode(201).extract().path("id");
        dataset = as(owner).body("{\"fileId\":\"" + file + "\",\"format\":\"JSON\",\"options\":{\"name\":\"flowers\"}}")
                .when().post(API + "/datasets/import").then().statusCode(201).extract().path("id");
        model = as(owner).body(ModelExamples.CREATE).when().post(MODELS).then().statusCode(201).extract().path("id");
    }

    @AfterEach
    void deleteEverything() {
        TestAuth.given().when().get(MODELS + model + "/files").then().extract().jsonPath().getList("fileId")
                .forEach(id -> TestAuth.given().when().delete(API + "/files/" + id));
        TestAuth.given().when().delete(MODELS + model);
        TestAuth.given().when().delete(API + "/datasets/" + dataset);
        TestAuth.given().when().delete(API + "/files/" + file);
        users.values().forEach(id -> TestAuth.given().when().delete(API + "/users/" + id).then().statusCode(204));
    }

    private String login(String name) {
        users.put(name, TestAuth.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"email\":\"" + name + "@merlab.local\",\"password\":\"" + PASSWORD
                        + "\",\"roles\":[\"ANALYST\"]}")
                .when().post(API + "/users").then().statusCode(201).extract().path("id"));
        return RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post(API + "/auth/login").then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private String training() {
        return ModelExamples.TRAIN.replace("dataset:3", "dataset:" + dataset);
    }

    private ValidatableResponse train(String body) {
        return as(owner).body(body).when().post(MODELS + model + "/train").then();
    }

    private ValidatableResponse predict(String body) {
        return as(owner).body(body).when().post(MODELS + model + "/predict").then();
    }

    private ValidatableResponse end(ValidatableResponse started) throws InterruptedException {
        String job = started.statusCode(202).header("Location", startsWith("http")).extract().path("jobId");
        for (int i = 0; i < 300; i++) {
            ValidatableResponse result = as(owner).when().get(API + "/jobs/" + job + "/result").then();
            if (result.extract().statusCode() != 409) {
                return result.statusCode(200);
            }
            Thread.sleep(50);
        }
        throw new AssertionError("job " + job + " does not end");
    }

    @Test
    void theExamplesOfSwaggerTrainAndPredict() throws Exception {
        predict(ModelExamples.PREDICT).statusCode(409).body("message", containsString("has not been trained"));
        String recipe = end(train(training())).body("status", equalTo("COMPLETED"), "result.modelId", equalTo(model),
                "result.modelVersion", equalTo(1)).extract().path("result.fileId");
        as(owner).when().get(MODELS + model).then().body("status", equalTo("READY"), "version", equalTo(1));
        as(owner).when().get(MODELS + model + "/files").then().body("fileId", contains(recipe), "format", contains("recipe"),
                "version", contains(1));
        ValidatableResponse answer = predict(ModelExamples.PREDICT).statusCode(200).body("modelId", equalTo(model),
                "modelVersion", equalTo(1), "outputs.type", contains("VECTOR", "VECTOR"));
        assertEquals("[[0.0], [2.0]]", answer.extract().path("outputs.value").toString());

        end(train(training().replace("\"treeCount\":15", "\"treeCount\":3"))).body("result.modelVersion", equalTo(2));
        predict(ModelExamples.PREDICT).body("modelVersion", equalTo(2));
        predict(ModelExamples.PREDICT.replaceFirst("\\{", "{\"version\":1,")).body("modelVersion", equalTo(1));
        predict(ModelExamples.PREDICT.replaceFirst("\\{", "{\"version\":3,")).statusCode(400)
                .body("details[0].field", equalTo("version"));
        end(as(owner).body(ModelExamples.PREDICT).when().post(MODELS + model + "/predict?mode=async").then())
                .body("result.modelVersion", equalTo(2), "result.outputs", hasSize(2));

        as(owner).when().delete(API + "/files/" + recipe).then().statusCode(204);
        predict(ModelExamples.PREDICT.replaceFirst("\\{", "{\"version\":1,")).statusCode(409)
                .body("message", containsString("was deleted"));
    }

    @Test
    void aMistakeIsAnsweredAtOnce() throws Exception {
        train(training().replace("\"treeCount\"", "\"trees\"").replace("\"$stack\",\"epochs\"", "{},\"epochs\""))
                .statusCode(400).body("details[0].field", equalTo("params.actions"));
        train(training().replace("\"name\":\"predict\"", "\"name\":\"guess\"")).statusCode(400)
                .body("details[0].field", equalTo("params.predict.name"));
        train(ModelExamples.TRAIN.replace("dataset:3", "dataset:999999999")).statusCode(404);
        train(training().replaceFirst("\\{", "{\"algorithm\":\"kmeans\",")).statusCode(409);
        String stranger = login("training-stranger");
        as(stranger).body(training()).when().post(MODELS + model + "/train").then().statusCode(404);
        as(stranger).body(ModelExamples.PREDICT).when().post(MODELS + model + "/predict").then().statusCode(404);

        // only known when it is created: the job fails, and so does the training
        end(train(training().replace("\"treeCount\"", "\"trees\""))).body("status", equalTo("FAILED"), "error.status",
                equalTo(400));
        as(owner).when().get(MODELS + model).then().body("status", equalTo("FAILED"));
        predict(ModelExamples.PREDICT).statusCode(409);
        end(train(training())).body("status", equalTo("COMPLETED"));
        predict("{\"inputs\":[{\"type\":\"TEXT\",\"value\":\"rose\"}]}").statusCode(400);
    }

    @Test
    void oneTrainingAtATimeAndNoneStaysAfterAStop() {
        assertTrue(models.startTraining(model));
        train(training()).statusCode(409).body("message", equalTo("Model " + model + " is being trained"));
        models.closeLeftBehind();
        as(owner).when().get(MODELS + model).then().body("status", equalTo("FAILED"));
    }

    @Test
    void aModelOfModelForgeIsNotHere() {
        int remote = as(owner).body(ModelExamples.CREATE_MODELFORGE).when().post(MODELS).then().extract().path("id");
        as(owner).body(training()).when().post(MODELS + remote + "/train").then().statusCode(503)
                .body("code", equalTo("ENGINE_NOT_INSTALLED"));
        as(owner).body(ModelExamples.PREDICT).when().post(MODELS + remote + "/predict").then().statusCode(503);
        as(owner).when().delete(MODELS + remote).then().statusCode(204);
    }
}
