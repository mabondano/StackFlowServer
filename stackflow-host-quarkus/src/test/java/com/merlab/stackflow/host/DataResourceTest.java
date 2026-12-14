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
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import com.merlab.stackflow.contract.data.DataExamples;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.storage.data.DataManagerService;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** F2.4: /signals, /signal-groups and /datasets, with their pages of values and rows. */
@QuarkusTest
class DataResourceTest {

    private static final String API = "/api/v1";
    private static final String PASSWORD = "Data-Test-2026";

    @Inject
    DataManagerService data;

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String stranger;

    @BeforeEach
    void createUsers() {
        owner = login("data-rest-owner", "ANALYST");
        stranger = login("data-rest-stranger", "ANALYST");
    }

    @AfterEach
    void deleteUsers() {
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

    private static int id(String ref) {
        return Integer.parseInt(ref.substring(ref.indexOf(':') + 1));
    }

    @Test
    void signalsAndTheirValues() {
        int created = as(owner).body(DataExamples.SIGNAL_CREATE).when().post(API + "/signals").then().statusCode(201)
                .body("name", equalTo("voice")).body("unit", equalTo("V")).body("sampleRate", equalTo(44100.0f))
                .body("length", equalTo(0)).body("meta.channel", equalTo(0)).extract().path("id");
        as(owner).body(DataExamples.SIGNAL_UPDATE).when().put(API + "/signals/" + created).then().statusCode(200)
                .body("name", equalTo("voice filtered")).body("description", equalTo("Low-pass at 3.4 kHz"));

        List<Double> ramp = IntStream.range(0, 70_000).mapToObj(i -> (double) i).toList();
        int saved = id(data.save("data-rest-owner", new StackElement(ElementType.SIGNAL, null, ramp, Map.of()),
                "signal:ramp"));
        as(owner).when().get(API + "/signals/" + saved + "/data?offset=65535&limit=3").then().statusCode(200)
                .body("total", equalTo(70_000)).body("values", contains(65_535.0f, 65_536.0f, 65_537.0f))
                .body("timestamps", nullValue());
        as(owner).when().get(API + "/signals/" + saved + "/data?limit=0").then().statusCode(400)
                .body("details[0].field", equalTo("limit"));
        as(owner).when().get(API + "/signals").then().statusCode(200).body("id", hasItem(created))
                .body("id", hasItem(saved));

        as(stranger).when().get(API + "/signals").then().body("id", not(hasItem(saved)));
        // DoD of group F: the stack loads stored data by its reference
        String byRef = "{\"expression\":\"mean\",\"inputs\":[{\"type\":\"SIGNAL\",\"ref\":\"signal:" + saved + "\"}]}";
        as(owner).body(byRef).when().post(API + "/stack/evaluate").then().statusCode(200)
                .body("stack[0].value", equalTo(34_999.5f));
        as(stranger).body(byRef).when().post(API + "/stack/evaluate").then().statusCode(404);
        as(stranger).when().get(API + "/signals/" + saved).then().statusCode(404)
                .body("message", equalTo("Signal not found: " + saved));
        as(stranger).when().get(API + "/signals/" + saved + "/data").then().statusCode(404);
        as(owner).body("{\"description\":\"no name\"}").when().post(API + "/signals").then().statusCode(400);

        as(owner).when().delete(API + "/signals/" + created).then().statusCode(204);
        as(owner).when().delete(API + "/signals/" + saved).then().statusCode(204);
        as(owner).when().get(API + "/signals/" + saved).then().statusCode(404);
    }

    @Test
    void aGroupGetsAndLosesSignals() {
        int left = id(data.save("data-rest-owner", new StackElement(ElementType.SIGNAL, null, List.of(1.0),
                Map.of()), "signal:left"));
        int right = id(data.save("data-rest-owner", new StackElement(ElementType.SIGNAL, null, List.of(2.0),
                Map.of()), "signal:right"));
        int group = as(owner).body(DataExamples.GROUP_CREATE).when().post(API + "/signal-groups").then()
                .statusCode(201).body("name", equalTo("stereo take 1")).extract().path("id");
        as(owner).when().put(API + "/signal-groups/" + group + "/signals/" + left).then().statusCode(200);
        as(owner).when().put(API + "/signal-groups/" + group + "/signals/" + right).then().statusCode(200)
                .body("signalIds", contains(left, right));
        as(owner).when().put(API + "/signal-groups/" + group + "/signals/" + right).then().statusCode(200)
                .body("signalIds", contains(left, right));
        as(owner).when().delete(API + "/signal-groups/" + group + "/signals/" + left).then().statusCode(200)
                .body("signalIds", contains(right));
        as(owner).when().delete(API + "/signal-groups/" + group + "/signals/" + left).then().statusCode(404);
        as(owner).when().get(API + "/signal-groups").then().statusCode(200).body("id", hasItem(group));
        as(stranger).when().get(API + "/signal-groups/" + group).then().statusCode(404);
        as(stranger).when().put(API + "/signal-groups/" + group + "/signals/" + right).then().statusCode(404);
        as(owner).when().delete(API + "/signals/" + right).then().statusCode(204);
        as(owner).when().get(API + "/signal-groups/" + group).then().statusCode(200).body("signalIds.size()", equalTo(0));
        as(owner).when().delete(API + "/signal-groups/" + group).then().statusCode(204);
        as(owner).when().delete(API + "/signals/" + left).then().statusCode(204);
    }

    @Test
    void aDatasetAndItsRows() {
        Map<String, Object> table = Map.of("inputs", List.of(List.of(1.0, 2.0), List.of(3.0, 4.0), List.of(5.0, 6.0)),
                "targets", List.of(List.of(0.0), List.of(1.0), List.of(0.0)));
        int dataset = id(data.save("data-rest-owner", new StackElement(ElementType.DATASET, null, table, Map.of()),
                "dataset:three rows"));
        as(owner).when().get(API + "/datasets/" + dataset).then().statusCode(200)
                .body("name", equalTo("three rows")).body("columns", contains("x0", "x1", "y0"))
                .body("rows", equalTo(3)).body("origin", equalTo("JOB"));
        as(owner).when().get(API + "/datasets/" + dataset + "/data?offset=1&limit=5").then().statusCode(200)
                .body("total", equalTo(3)).body("rows[0]", contains(3.0f, 4.0f, 1.0f)).body("rows.size()", equalTo(2));
        as(owner).body(DataExamples.DATASET_RENAME).when().put(API + "/datasets/" + dataset).then().statusCode(200)
                .body("name", equalTo("EURUSD H1 2026"));
        as(owner).body("{\"name\":\" \"}").when().put(API + "/datasets/" + dataset).then().statusCode(400);
        as(owner).when().get(API + "/datasets").then().statusCode(200).body("id", hasItem(dataset));
        as(stranger).when().get(API + "/datasets/" + dataset + "/data").then().statusCode(404)
                .body("message", equalTo("Dataset not found: " + dataset));
        as(owner).when().delete(API + "/datasets/" + dataset).then().statusCode(204);
        as(owner).when().get(API + "/datasets/" + dataset).then().statusCode(404);
    }
}
