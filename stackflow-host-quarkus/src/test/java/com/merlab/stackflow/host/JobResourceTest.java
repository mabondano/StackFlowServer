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
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.oneOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.job.JobExamples;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /jobs} (D4.2) in the running application, with real users and {@link JobCheckHandler}. */
@QuarkusTest
class JobResourceTest {

    private static final String JOBS = "/api/v1/jobs";
    private static final String USERS = "/api/v1/users";
    private static final String PASSWORD = "Job-Test-2026";
    private static final String ENDLESS = "{\"type\":\"TEST_ECHO\",\"payload\":{\"endless\":true}}";

    @Inject
    EntityManager em;

    private final Map<String, Integer> users = new LinkedHashMap<>();
    private final List<String> created = new ArrayList<>();
    private String owner;
    private String stranger;
    private String admin;

    @BeforeEach
    void createUsers() {
        owner = login("job-owner", "ANALYST");
        stranger = login("job-stranger", "ANALYST");
        admin = login("job-admin", "ADMIN");
    }

    @AfterEach
    void deleteEverything() throws InterruptedException {
        for (String id : created) {
            as(admin).when().delete(JOBS + "/" + id).then().statusCode(oneOf(202, 409));
            waitFor(admin, id, "COMPLETED", "FAILED", "CANCELLED");
        }
        QuarkusTransaction.requiringNew().run(() -> created.forEach(id -> {
            em.createQuery("DELETE FROM JobEvents e WHERE e.job.id = :id").setParameter("id", id).executeUpdate();
            em.createQuery("DELETE FROM JobQueue j WHERE j.id = :id").setParameter("id", id).executeUpdate();
        }));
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

    private String create(String body) {
        String id = as(owner).body(body).when().post(JOBS).then().statusCode(202).extract().path("jobId");
        created.add(id);
        return id;
    }

    private static void waitFor(String token, String id, String... states) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        String status;
        while (!List.of(states).contains(status = as(token).when().get(JOBS + "/" + id).path("status"))) {
            assertTrue(System.nanoTime() < end, "still " + status + ", expected " + List.of(states));
            Thread.sleep(20);
        }
    }

    @Test
    void theLifeOfAJob() throws Exception {
        Response accepted = as(owner).header("X-Correlation-Id", "job-test-1").body(JobExamples.CREATE_ECHO)
                .when().post(JOBS);
        accepted.then().statusCode(202).body("type", equalTo("TEST_ECHO")).body("correlationId", equalTo("job-test-1"));
        String id = accepted.path("jobId");
        created.add(id);
        accepted.then().header("Location", endsWith("/stackflow/api/v1/jobs/" + id));
        waitFor(owner, id, "COMPLETED");
        as(owner).when().get(JOBS + "/" + id).then().statusCode(200)
                .body("createdAt", notNullValue()).body("startedAt", notNullValue()).body("finishedAt", notNullValue());
        as(owner).when().get(JOBS + "/" + id + "/events").then().statusCode(200)
                .body("status", equalTo("COMPLETED")).body("events.status", contains("STARTED"))
                .body("nextSequence", equalTo(1));
        as(owner).queryParam("after", 1).when().get(JOBS + "/" + id + "/events").then().statusCode(200)
                .body("events.size()", equalTo(0)).body("nextSequence", equalTo(1));
        as(owner).when().get(JOBS + "/" + id + "/result").then().statusCode(200)
                .body("status", equalTo("COMPLETED")).body("result.correlationId", equalTo("job-test-1"))
                .body("result.jobId", equalTo(id))
                .body("completedAt", notNullValue()).body("$", not(hasKey("error")));
        as(owner).when().delete(JOBS + "/" + id).then().statusCode(409).body("code", equalTo("CONFLICT"))
                .body("message", equalTo("Job " + id + " is COMPLETED and cannot be cancelled"));
    }

    @Test
    void aRunningJobIsCancelled() throws Exception {
        String id = create(ENDLESS);
        waitFor(owner, id, "RUNNING");
        as(owner).when().get(JOBS + "/" + id + "/result").then().statusCode(409).body("code", equalTo("JOB_NOT_FINISHED"));
        as(owner).when().delete(JOBS + "/" + id).then().statusCode(202).body("status", oneOf("CANCELLING", "CANCELLED"));
        waitFor(owner, id, "CANCELLED");
        as(owner).when().get(JOBS + "/" + id + "/result").then().statusCode(200).body("status", equalTo("CANCELLED"))
                .body("$", not(hasKey("result"))).body("$", not(hasKey("error")));
    }

    @Test
    void onlyTheOwnerAndAnAdminSeeAJob() throws Exception {
        String id = create(ENDLESS);
        waitFor(owner, id, "RUNNING");
        for (String path : List.of("", "/events", "/result")) {
            as(stranger).when().get(JOBS + "/" + id + path).then().statusCode(404)
                    .body("message", equalTo("Job not found: " + id));
        }
        as(stranger).when().delete(JOBS + "/" + id).then().statusCode(404);
        as(stranger).when().get(JOBS).then().statusCode(200).body("total", equalTo(0));
        as(admin).when().get(JOBS + "/" + id).then().statusCode(200).body("status", equalTo("RUNNING"));
        as(admin).queryParam("status", "RUNNING").when().get(JOBS).then().statusCode(200)
                .body("items.find { it.jobId == '" + id + "' }", notNullValue());
    }

    @Test
    void theListIsFilteredAndPaged() throws Exception {
        String first = create(JobExamples.CREATE_ECHO);
        waitFor(owner, first, "COMPLETED");
        // the database keeps whole seconds; jobs of the same second have no order
        QuarkusTransaction.requiringNew().run(() -> em.createQuery("UPDATE JobQueue j SET j.createdAt = :t WHERE j.id = :id")
                .setParameter("t", Instant.now().minusSeconds(60)).setParameter("id", first).executeUpdate());
        String second = create(ENDLESS);
        waitFor(owner, second, "RUNNING");
        as(owner).when().get(JOBS).then().statusCode(200).body("items.jobId", contains(second, first))
                .body("total", equalTo(2)).body("limit", equalTo(50));
        as(owner).queryParams(Map.of("status", "COMPLETED", "type", "")).when().get(JOBS).then().statusCode(200)
                .body("items.jobId", contains(first)).body("total", equalTo(1));
        as(owner).queryParams(Map.of("offset", 1, "limit", 1)).when().get(JOBS).then().statusCode(200)
                .body("items.jobId", contains(first)).body("total", equalTo(2));
        as(owner).queryParam("status", "SLEEPING").when().get(JOBS).then().statusCode(400)
                .body("details[0].field", equalTo("status"));
        as(owner).queryParam("limit", 501).when().get(JOBS).then().statusCode(400);
    }

    @Test
    void aWrongRequestGivesNoJob() {
        as(owner).body("{\"type\":\"SLEEP\"}").when().post(JOBS).then().statusCode(400)
                .body("details[0].field", equalTo("type"));
        as(owner).body("{\"type\":\"TEST_ECHO\",\"payload\":{\"wrong\":1}}").when().post(JOBS).then().statusCode(400);
        as(owner).body("{\"type\":\"MODELFORGE_TRAIN\"}").when().post(JOBS).then().statusCode(409)
                .body("code", equalTo("CAPABILITY_NOT_SUPPORTED"));
        as(owner).when().get(JOBS).then().statusCode(200).body("total", equalTo(0));
        for (String unknown : List.of("42", UUID.randomUUID().toString())) {
            as(owner).when().get(JOBS + "/" + unknown).then().statusCode(404).body("code", equalTo("NOT_FOUND"));
        }
    }

    @Test
    void aViewerOnlyReads() {
        TestAuth.givenAs("VIEWER").when().get(JOBS).then().statusCode(200).body("total", equalTo(0));
        TestAuth.givenAs("VIEWER").contentType(ContentType.JSON).body(JobExamples.CREATE_ECHO).when().post(JOBS).then()
                .statusCode(403);
        TestAuth.givenAs("VIEWER").when().delete(JOBS + "/" + UUID.randomUUID()).then().statusCode(403);
        RestAssured.given().when().get(JOBS).then().statusCode(401);
        // a valid token, but the user does not exist (any more)
        TestAuth.givenAs("ANALYST").contentType(ContentType.JSON).body(JobExamples.CREATE_ECHO).when().post(JOBS).then()
                .statusCode(401);
    }

    @Test
    void swaggerOffersExamplesAndDropdowns() {
        String jobs = "paths.'/stackflow/api/v1/jobs'.";
        RestAssured.given().queryParam("format", "json").when().get("/q/openapi").then().statusCode(200)
                .body(jobs + "post.requestBody.content.'application/json'.examples.echo.value.type", equalTo("TEST_ECHO"))
                .body(jobs + "post.responses.'202'.headers", hasKey("Location"))
                .body(jobs + "get.parameters.find { it.name == 'status' }.schema.enum.size()", equalTo(6))
                .body(jobs + "get.parameters.find { it.name == 'type' }.schema.enum.size()", equalTo(14))
                .body(jobs + "get.responses.'200'.content.'application/json'.schema.properties.items.items.'$ref'",
                        equalTo("#/components/schemas/JobDTO"));
    }
}
