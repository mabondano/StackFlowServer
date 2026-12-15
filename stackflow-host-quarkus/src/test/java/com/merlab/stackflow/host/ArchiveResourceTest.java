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
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.archive.ArchiveExamples;
import com.merlab.stackflow.contract.usecase.UseCaseExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /archives} (G5.3) with the real database: an owner, a member of the project and a stranger. */
@QuarkusTest
class ArchiveResourceTest {

    private static final String API = "/api/v1";
    private static final String ARCHIVES = API + "/archives";
    private static final String PASSWORD = "Archive-Test-2026";

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private String owner;
    private String member;
    private String stranger;

    @BeforeEach
    void createUsers() {
        owner = login("archive-owner");
        member = login("archive-member");
        stranger = login("archive-stranger");
    }

    @AfterEach
    void deleteEverything() {
        List<Integer> projects = as(owner).when().get(API + "/projects").then().extract().path("id");
        projects.forEach(id -> as(owner).when().delete(API + "/projects/" + id).then().statusCode(204));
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

    private int created(String path, String body) {
        return as(owner).body(body).when().post(API + path).then().statusCode(201).extract().path("id");
    }

    private static String versions(String type, int id) {
        return ARCHIVES + "?entityType=" + type + "&entityId=" + id;
    }

    private static String scenario(int window, Integer project) {
        return "{\"name\":\"window " + window + "\",\"config\":{\"window\":" + window + "}"
                + (project == null ? "" : ",\"projectId\":" + project)
                + ",\"stackSnapshot\":[{\"type\":\"SIGNAL\",\"value\":[1.0,2.5],\"meta\":{\"unit\":\"V\"}}]}";
    }

    @Test
    void aScenarioGoesBackAndForthAgain() {
        int project = created("/projects", "{\"name\":\"archive-test\"}");
        as(owner).body("{\"userId\":" + users.get("archive-member") + "}").when()
                .post(API + "/projects/" + project + "/members").then().statusCode(201);
        int id = created("/scenarios", scenario(20, project));
        String path = API + "/scenarios/" + id;
        as(owner).when().get(versions("SCENARIO", id)).then().statusCode(200).body("total", equalTo(0));
        as(owner).body(scenario(20, project)).when().put(path).then().statusCode(200); // the same
        as(owner).body(scenario(30, project)).when().put(path).then().statusCode(200);
        as(owner).body(scenario(40, project)).when().put(path).then().statusCode(200);

        int first = as(member).when().get(versions("SCENARIO", id)).then().statusCode(200).body("total", equalTo(2))
                .body("items.version", contains(2, 1)).body("items[0].description", equalTo("before a change"))
                .body("items[0].createdBy", equalTo(users.get("archive-owner"))).body("items[0]", not(hasKey("content")))
                .extract().path("items[1].id");
        as(member).when().get(ARCHIVES + "/" + first).then().statusCode(200).body("content.config.window", equalTo(20))
                .body("content.stackSnapshot[0].meta.unit", equalTo("V")).body("entityId", equalTo(id));

        as(member).when().post(ARCHIVES + "/" + first + "/rollback").then().statusCode(403);
        as(stranger).when().post(ARCHIVES + "/" + first + "/rollback").then().statusCode(404);
        as(stranger).when().get(ARCHIVES + "/" + first).then().statusCode(404);
        as(stranger).when().get(versions("SCENARIO", id)).then().statusCode(404);

        int backup = as(owner).body(ArchiveExamples.ROLLBACK).when().post(ARCHIVES + "/" + first + "/rollback").then()
                .statusCode(200).body("reason", equalTo("bad window")).body("archiveId", equalTo(first))
                .body("entityType", equalTo("SCENARIO")).body("entityId", equalTo(id))
                .body("rolledBackAt", notNullValue()).extract().path("backupArchiveId");
        as(owner).when().get(path).then().body("name", equalTo("window 20")).body("config.window", equalTo(20))
                .body("stackSnapshot[0].value", contains(1.0f, 2.5f)).body("projectId", equalTo(project));
        as(owner).when().get(ARCHIVES + "/" + backup).then().body("version", equalTo(3))
                .body("description", equalTo("before the rollback to version 1: bad window"));
        as(owner).when().post(ARCHIVES + "/" + first + "/rollback").then().statusCode(200)
                .body("$", not(hasKey("backupArchiveId"))); // it is already so
        as(owner).when().post(ARCHIVES + "/" + backup + "/rollback").then().statusCode(200);
        as(owner).when().get(path).then().body("config.window", equalTo(40));

        as(owner).when().delete(path).then().statusCode(204);
        as(owner).when().get(ARCHIVES + "/" + first).then().statusCode(404);
    }

    @Test
    void aDeletedFileDoesNotComeBack() {
        String file = RestAssured.given().header("Authorization", "Bearer " + owner)
                .multiPart("file", "note.txt", "voice".getBytes(StandardCharsets.UTF_8), "text/plain")
                .when().post(API + "/files").then().statusCode(201).extract().path("id").toString();
        int id = created("/scenarios", scenario(20, null).replaceFirst("\\{",
                "{\"data\":[{\"ref\":\"file:" + file + "\",\"role\":\"input\"}],"));
        int data = as(owner).when().get(API + "/scenarios/" + id).then().extract().path("data[0].id");
        as(owner).when().delete(API + "/scenarios/" + id + "/entities/" + data).then().statusCode(204);
        int archive = as(owner).when().get(versions("SCENARIO", id)).then().body("total", equalTo(1)).extract()
                .path("items[0].id");
        as(owner).when().delete(API + "/files/" + file).then().statusCode(204);
        as(owner).when().post(ARCHIVES + "/" + archive + "/rollback").then().statusCode(400)
                .body("details[0].field", equalTo("data[0].ref"));
        as(owner).when().get(versions("SCENARIO", id)).then().body("total", equalTo(1));
    }

    @Test
    void aUseCaseGetsItsStepsBack() {
        int id = created("/usecases", UseCaseExamples.CREATE_STEPS);
        String path = API + "/usecases/" + id;
        Object steps = as(owner).when().get(path).then().extract().path("steps");
        as(owner).body(UseCaseExamples.CREATE_IDEA).when().put(path).then().statusCode(200).body("status", equalTo("DRAFT"));
        int archive = as(owner).when().get(versions("USE_CASE", id)).then().statusCode(200).body("total", equalTo(1))
                .extract().path("items[0].id");
        as(owner).body("{}").when().post(ARCHIVES + "/" + archive + "/rollback").then().statusCode(200)
                .body("entityType", equalTo("USE_CASE"));
        assertEquals(steps, as(owner).when().get(path).then().body("status", equalTo("READY")).extract().path("steps"));
    }

    /** More than fifty changes, eight at a time: every number is there once, and the last fifty stay. */
    @Test
    void onlyTheLastVersionsStay() {
        int id = created("/scenarios", scenario(1, null));
        IntStream.range(0, 7).forEach(round -> IntStream.range(0, 8).mapToObj(i -> CompletableFuture.runAsync(
                () -> as(owner).body(scenario(2 + round * 8 + i, null)).when().put(API + "/scenarios/" + id).then()
                        .statusCode(200))).toList().forEach(CompletableFuture::join));
        as(owner).when().get(versions("SCENARIO", id) + "&limit=100").then().body("total", equalTo(50))
                .body("items.version", equalTo(IntStream.range(0, 50).mapToObj(i -> 56 - i).toList()));
    }

    @Test
    void wrongRequestsAreRefused() {
        as(owner).when().get(ARCHIVES).then().statusCode(400);
        as(owner).when().get(ARCHIVES + "?entityType=PIPELINE&entityId=1").then().statusCode(400)
                .body("details[0].field", equalTo("entityType"));
        as(owner).when().get(versions("USE_CASE", 999_999_999)).then().statusCode(404);
        as(owner).when().post(ARCHIVES + "/999999999/rollback").then().statusCode(404);
        TestAuth.givenAs("VIEWER").when().get(versions("SCENARIO", 1)).then().statusCode(403);
        RestAssured.given().when().get(versions("SCENARIO", 1)).then().statusCode(401);
    }
}
