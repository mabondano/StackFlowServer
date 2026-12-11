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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.ml.AlgorithmExamples;
import com.merlab.stackflow.contract.ml.MlExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** {@code /ml} (E4.3) with the real MerLabCore. */
@QuarkusTest
class AlgorithmResourceTest {

    @Inject
    DataSource database;

    private static final String PATH = "/api/v1/ml";
    private static final String K_MEANS = "com.merlab.signals.ml.KMeansProcessor2";

    private static String token;

    private static ValidatableResponse get(String path) {
        return TestAuth.givenAs("VIEWER").when().get(PATH + path).then();
    }

    private static void sameJson(String expected, ValidatableResponse actual) {
        assertEquals(JsonPath.from(expected).getMap("$"),
                JsonPath.from(actual.statusCode(200).extract().asString()).getMap("$"));
    }

    @Test
    void theListsAreSeparateAndComplete() {
        get("/algorithms").statusCode(200).body("total", equalTo(329));
        get("/components").body("total", equalTo(113));
        get("/examples").body("total", equalTo(269));
        get("/catalog").body("total", equalTo(738));
        get("/algorithms?limit=500").body("items.id", hasItem(K_MEANS)).body("items.id", not(hasItem("KMeans")));
        get("/examples?limit=500").body("items.key", hasItem("KMeans")).body("items.key", not(hasItem("MLPReg1")));
    }

    /** In the list, but with a reason instead of a window on the server (E7.1). */
    @Test
    void whatDrawsIsNotOffered() {
        withAnalyst(() -> {
            for (String name : List.of("core.SignalPlotter", "plot.SignalPlotter", "plot.PlotlyTestApp")) {
                runAlgorithm("com.merlab.signals." + name, "", "{\"actions\":[{\"name\":\"plotSignal\"}]}").statusCode(409)
                        .body("message", containsString("draws in a window; the REST gives the values"));
            }
        });
    }

    @Test
    void theFilters() {
        get("/algorithms?q=kmeans&category=ML&status=IMPLEMENTED").body("items.id", is(List.of(K_MEANS)));
        get("/examples?category=clustering&q=").body("items.category", everyItem(is("Clustering")));
        get("/catalog?q=MLPReg1&status=").body("items.find { it.id == 'MLPReg1' }.executable", equalTo(false));
        get("/algorithms?status=OLD").statusCode(400);
        get("/components?limit=0").statusCode(400);
    }

    @Test
    void theExamplesAreReal() {
        sameJson(MlExamples.K_MEANS, get("/algorithms/" + K_MEANS));
        sameJson(MlExamples.ALGORITHMS, get("/algorithms?q=kmeans&limit=1"));
        sameJson(MlExamples.EXAMPLES, get("/examples?q=kmeans&limit=1"));
    }

    /** A job belongs to a user of the database. */
    private static void withAnalyst(Runnable test) {
        int id = TestAuth.given().contentType(ContentType.JSON).body("{\"username\":\"ml-analyst\",\"email\":"
                + "\"ml-analyst@merlab.local\",\"password\":\"Ml-Test-2026\",\"roles\":[\"ANALYST\"]}")
                .when().post("/api/v1/users").then().statusCode(201).extract().path("id");
        try {
            token = RestAssured.given().contentType(ContentType.JSON)
                    .body("{\"username\":\"ml-analyst\",\"password\":\"Ml-Test-2026\"}")
                    .when().post("/api/v1/auth/login").then().statusCode(200).extract().path("token");
            test.run();
        } finally {
            TestAuth.given().when().delete("/api/v1/users/" + id).then().statusCode(204);
        }
    }

    private static ValidatableResponse run(String key, String mode) {
        return RestAssured.given().header("Authorization", "Bearer " + token)
                .when().post(PATH + "/examples/" + key + "/runs" + mode).then();
    }

    @Test
    void runsADemo() {
        withAnalyst(() -> {
            String job = run("KMeans", "").statusCode(202).body("type", equalTo("ML_EXAMPLE")).extract().path("jobId");
            run("KMeans", "?mode=async").statusCode(202).header("Location", containsString("/stackflow/api/v1/jobs/"));
            run("KMeans", "?mode=").statusCode(202).header("Location", not(endsWith(job)));
            run("kmeans", "?mode=sync").statusCode(200).body("success", equalTo(true))
                    .body("consoleOutput", not(equalTo(""))).body("chartHtml", containsString("<html"));
        });
    }

    private static ValidatableResponse runAlgorithm(String id, String mode, String body) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON).body(body)
                .when().post(PATH + "/algorithms/" + id + "/runs" + mode).then();
    }

    private static ValidatableResponse runExample(String name) {
        AlgorithmExamples.Example found = AlgorithmExamples.ALL.stream().filter(example -> example.name().equals(name))
                .findFirst().orElseThrow();
        String body = found.body().replace("localhost:8090", "localhost:" + RestAssured.port);
        return runAlgorithm(found.id(), "", body).log().ifError().statusCode(200).body("success", equalTo(true));
    }

    /** The examples of E7.8 store tables. */
    @AfterEach
    void noTablesStay() throws SQLException {
        try (Connection connection = database.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS ml_points, ml_xor");
        }
    }

    /** Each example of Swagger UI works as it is, with the right numbers. */
    @Test
    void theExamplesOfSwaggerWork() {
        withAnalyst(() -> {
            List<Executable> comparisons = new ArrayList<>();
            for (AlgorithmExamples.Example example : AlgorithmExamples.ALL) {
                String answer = runExample(example.name()).extract().asString();
                comparisons.add(() -> DirectAlgorithms.compare(example, answer));
            }
            assertAll(comparisons);
            runExample(AlgorithmExamples.RANDOM_FOREST_ID).body("results[1].value", equalTo(List.of(1.0f)));
            runExample(AlgorithmExamples.K_NEAREST_ID).body("results[0].value", equalTo(List.of(1.0f)));
            runExample(AlgorithmExamples.RBF_SVM_ID).body("results[1].value", equalTo(List.of(1.0f)));
            runExample(AlgorithmExamples.MLP_ID).body("results[0].errors.size()", equalTo(10))
                    .body("results[1].value[0]", greaterThan(0.9f)).body("results[2].value[0]", lessThan(0.1f));
            runExample(AlgorithmExamples.MOVING_AVERAGE_ID).body("results[0].value", equalTo(List.of(2.0f, 3.0f, 4.0f)));
            runExample(AlgorithmExamples.BIG_GAN_ID).body("results[0].value.size()", equalTo(3));
        });
    }

    /** The label is right for the place of every point: 0 inside, 1 in the ring. */
    @Test
    void theCircles() {
        withAnalyst(() -> {
            JsonPath table = runExample("com.merlab.signals.data.synthetic.SyntheticCirclesLoader").extract().jsonPath();
            List<List<Float>> points = table.getList("results[0].value.inputs");
            List<List<Float>> labels = table.getList("results[0].value.targets");
            assertEquals(100, points.size());
            for (int i = 0; i < points.size(); i++) {
                double radius = Math.hypot(points.get(i).get(0), points.get(i).get(1));
                assertTrue(labels.get(i).get(0) == 0 ? radius <= 1.0001 : radius >= 1.2499 && radius <= 2.5001, "point " + i);
            }
            runAlgorithm("com.merlab.signals.data.synthetic.SyntheticCirclesDataset", "", "{\"actions\":[{\"name\":"
                    + "\"generate\",\"data\":{\"n\":2000000000,\"rInt\":1,\"rExt\":2}}]}").statusCode(400)
                    .body("details[0].message", equalTo("must be at most 1000000"));
        });
    }

    /** The tables of StackFlow are out of reach, and a missing one has a clear reason, without the name of the database. */
    @Test
    void theTablesOfTheDatabase() {
        withAnalyst(() -> {
            String load = "{\"actions\":[{\"name\":\"loadDataSet\",\"data\":{\"tableName\":\"%s\"}}]}";
            String tables = "com.merlab.signals.persistence.DatabaseManager";
            runAlgorithm(tables, "?mode=sync", load.formatted("users")).statusCode(400)
                    .body("details[0].message", equalTo("must be a name of letters, digits and _ that begins with ml_"));
            runAlgorithm(tables, "?mode=sync", load.formatted("ml_nothing")).statusCode(422)
                    .body("message", equalTo("actions[0]: Table 'ml_nothing' doesn't exist"));
            runExample("com.merlab.signals.persistence.SignalPersistenceFacade").body("saved.size()", equalTo(1));
        });
    }

    /** A file only inside the folder of the server, and a clear reason if it is not there (E7.3). */
    @Test
    void theFilesOfATable() {
        withAnalyst(() -> {
            String load = "{\"actions\":[{\"name\":\"loadFromCsv\",\"data\":{\"path\":\"%s\"}}]}";
            runAlgorithm("com.merlab.signals.data.DataSetIO", "", load.formatted("../../pom.xml")).statusCode(400)
                    .body("details[0].field", equalTo("actions[0].data.path"));
            runAlgorithm("com.merlab.signals.data.DataSetIO", "?mode=sync", load.formatted("nothing.csv")).statusCode(422)
                    .body("message", equalTo("actions[0]: the server does not have the file nothing.csv"));
        });
    }

    /** {@code withAnalyst} deletes the user while the jobs are still ending: it must not fail (E7.3). */
    @Test
    void theUserLeavesBeforeTheJobsEnd() {
        withAnalyst(() -> {
            for (int i = 0; i < 5; i++) {
                runAlgorithm("com.merlab.signals.data.synthetic.SyntheticCirclesLoader", "?mode=async",
                        "{\"params\":{\"n\":1000,\"rInt\":1,\"rExt\":2},\"actions\":[{\"name\":\"load\"}]}").statusCode(202);
            }
        });
    }

    /** From E6 on, the examples of a family use every method of its classes. */
    @Test
    void theExamplesUseEveryMethod() {
        for (String id : DirectAlgorithms.COMPLETE) {
            Set<String> methods = new TreeSet<>();
            for (Map<String, Object> action : get("/algorithms/" + id).statusCode(200).extract().jsonPath()
                    .<Map<String, Object>>getList("actions")) {
                Set<Object> inputs = new TreeSet<>();
                if (action.get("data") instanceof List<?> data) {
                    data.forEach(input -> inputs.add(((Map<?, ?>) input).get("name")));
                }
                methods.add(action.get("name") + " " + inputs);
            }
            Set<String> used = new TreeSet<>(DirectAlgorithms.WITHOUT_EXAMPLE);
            AlgorithmExamples.ALL.stream().filter(example -> example.id().equals(id))
                    .flatMap(example -> JsonPath.from(example.body()).<Map<String, Object>>getList("actions").stream())
                    .forEach(action -> used.add(action.get("name") + " " + (action.get("data") instanceof Map<?, ?> data
                            ? new TreeSet<>(data.keySet()) : "[]")));
            methods.removeAll(used);
            assertEquals(Set.of(), methods, id);
        }
    }

    @Test
    void runsAnAlgorithm() {
        withAnalyst(() -> {
            sameJson(MlExamples.RESULT_K_MEANS, runAlgorithm(K_MEANS, "", AlgorithmExamples.K_MEANS));
            sameJson(MlExamples.RESULT_K_MEANS, runAlgorithm(K_MEANS, "?mode=", AlgorithmExamples.K_MEANS));
            String job = runAlgorithm(K_MEANS.toUpperCase(), "?mode=async", AlgorithmExamples.K_MEANS).statusCode(202)
                    .body("type", equalTo("ML_ALGORITHM")).header("Location", containsString("/stackflow/api/v1/jobs/"))
                    .extract().path("jobId");
            jobResult(job).body("result.state.labels", equalTo(List.of(1, 1, 0, 0)))
                    .body("result.success", equalTo(true));
        });
    }

    private static ValidatableResponse jobResult(String job) {
        for (int i = 0; i < 100; i++) {
            ValidatableResponse answer = RestAssured.given().header("Authorization", "Bearer " + token)
                    .when().get("/api/v1/jobs/" + job + "/result").then();
            if (answer.extract().statusCode() == 200) {
                return answer;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new AssertionError("the job does not end");
    }

    @Test
    void saysWhatIsWrongWithTheData() {
        withAnalyst(() -> {
            runAlgorithm(K_MEANS, "", "{\"params\":{\"k\":2,\"seed\":42}}").statusCode(400)
                    .body("details[0].field", equalTo("params"))
                    .body("details[0].message", equalTo("needs [k, maxIters, seed], got [k, seed]"));
            runAlgorithm(K_MEANS, "", AlgorithmExamples.K_MEANS.replace("\"k\":2", "\"k\":9")).statusCode(422)
                    .body("message", equalTo(JsonPath.from(MlExamples.ERROR_VALUES).getString("message")));
            runAlgorithm("com.merlab.signals.ml.GeneticAlgorithmProcessor", "", "{}").statusCode(409)
                    .body("message", equalTo(JsonPath.from(MlExamples.ERROR_FORMULA).getString("message")));
            runAlgorithm("com.merlab.signals.core.Signal", "", "{}").statusCode(409);
            runAlgorithm("smooth", "", "{}").statusCode(404);
            runAlgorithm(K_MEANS, "?mode=fast", "{}").statusCode(400);
            runAlgorithm(K_MEANS, "", "{\"actions\":[{}]}").statusCode(400);
            runAlgorithm(K_MEANS, "", "{\"k\":2}").statusCode(400);
            runAlgorithm(K_MEANS, "", "").statusCode(400);
        });
        TestAuth.givenAs("VIEWER").contentType(ContentType.JSON).body("{}").when()
                .post(PATH + "/algorithms/" + K_MEANS + "/runs").then().statusCode(403);
    }

    @Test
    void saysWhyItDoesNotRun() {
        withAnalyst(() -> {
            run("RealDataFromDB", "?mode=sync").statusCode(422).body("code", equalTo("UNPROCESSABLE_RESULT"))
                    .body("message", containsString("Missing database config"));
            run("MLPReg1", "?mode=sync").statusCode(409)
                    .body("message", equalTo(JsonPath.from(MlExamples.ERROR_WINDOW).getString("message")));
            run("smooth", "").statusCode(404);
            run("KMeans", "?mode=fast").statusCode(400);
        });
        get("/algorithms/smooth").statusCode(404).body("message", equalTo("Algorithm not found: smooth"));
        TestAuth.givenAs("VIEWER").when().post(PATH + "/examples/KMeans/runs").then().statusCode(403);
        RestAssured.given().when().get(PATH + "/catalog").then().statusCode(401);
    }

    @Test
    void swaggerShowsIt() {
        String path = "paths.'/stackflow/api/v1/ml/";
        RestAssured.given().queryParam("format", "json").when().get("/q/openapi").then().statusCode(200)
                .body(path + "examples/{key}/runs'.post.parameters.find { it.name == 'key' }.example", equalTo("KMeans"))
                .body(path + "examples/{key}/runs'.post.parameters.find { it.name == 'mode' }.example", equalTo("sync"))
                .body(path + "algorithms/{id}/runs'.post.requestBody.content.'application/json'.examples.keySet()",
                        equalTo(AlgorithmExamples.ALL.stream().map(AlgorithmExamples.Example::name)
                                .collect(Collectors.toCollection(LinkedHashSet::new))))
                .body(path + "algorithms'.get.responses.'200'.content.'application/json'.examples.kmeans.value",
                        hasKey("items"));
    }
}
