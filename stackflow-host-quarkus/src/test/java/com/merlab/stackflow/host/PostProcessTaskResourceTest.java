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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.job.JobExamples;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobQuery;
import com.merlab.stackflow.domain.job.JobStatus;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.job.PostProcessTask;
import com.merlab.stackflow.domain.job.PostProcessTask.State;
import com.merlab.stackflow.jobs.OrchestratorService;
import com.merlab.stackflow.jobs.PostProcessService;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.PostProcessTaskDao;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Follow-up jobs (D6.1) in the running application, with real users, database and threads. */
@QuarkusTest
class PostProcessTaskResourceTest {

    private static final String USERS = "/api/v1/users";
    private static final String PASSWORD = "Follow-Test-2026";
    private static final List<String> NAMES = List.of("follow-owner", "follow-stranger", "follow-admin");

    @Inject
    OrchestratorService orchestrator;

    @Inject
    PostProcessService followUps;

    @Inject
    PostProcessTaskDao tasks;

    @Inject
    JobQueueDao jobs;

    @Inject
    EntityManager em;

    private String owner;
    private String stranger;
    private String admin;

    @BeforeEach
    void createUsers() throws InterruptedException {
        deleteEverything();
        owner = login(NAMES.get(0), "ANALYST");
        stranger = login(NAMES.get(1), "ANALYST");
        admin = login(NAMES.get(2), "ADMIN");
    }

    @AfterEach
    void deleteEverything() throws InterruptedException {
        for (Job job : ownJobs()) {
            orchestrator.cancel(job.id());
        }
        for (Job job : ownJobs()) {
            waitForEnd(job.id());
        }
        List<String> ids = ownJobs().stream().map(job -> job.id().toString()).toList();
        QuarkusTransaction.requiringNew().run(() -> {
            em.createQuery("DELETE FROM PostProcessTasks t WHERE t.job.id IN :ids").setParameter("ids", ids).executeUpdate();
            em.createQuery("DELETE FROM JobEvents e WHERE e.job.id IN :ids").setParameter("ids", ids).executeUpdate();
            em.createQuery("DELETE FROM JobQueue j WHERE j.id IN :ids").setParameter("ids", ids).executeUpdate();
        });
        em.createQuery("SELECT u.id FROM Users u WHERE u.username IN :names", Number.class).setParameter("names", NAMES)
                .getResultList()
                .forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
    }

    private List<Job> ownJobs() {
        return jobs.list(new JobQuery(null, null, NAMES.get(0), 0, 200));
    }

    private static String login(String name, String role) {
        TestAuth.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"email\":\"" + name + "@merlab.local\",\"password\":\"" + PASSWORD
                        + "\",\"roles\":[\"" + role + "\"]}")
                .when().post(USERS).then().statusCode(201);
        return RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + name + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post("/api/v1/auth/login").then().statusCode(200).extract().path("token");
    }

    private static RequestSpecification as(String token) {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private static String path(Object job) {
        return "/api/v1/jobs/" + job + "/post-process-tasks";
    }

    private JobId job(Map<String, Object> payload) {
        return orchestrator.scheduleJob(JobType.TEST_ECHO, payload, "c0ffee", NAMES.get(0));
    }

    private JobStatus waitForEnd(JobId id) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        JobStatus status;
        while (!(status = jobs.find(id).orElseThrow().status()).isFinal()) {
            assertTrue(System.nanoTime() < end, "still " + status);
            Thread.sleep(20);
        }
        return status;
    }

    private List<PostProcessTask> decided(JobId id) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        List<PostProcessTask> all;
        while ((all = tasks.list(id)).stream().anyMatch(task -> task.state() == State.WAITING)) {
            assertTrue(System.nanoTime() < end, "still waiting: " + all);
            Thread.sleep(20);
        }
        return all;
    }

    @Test
    void theEndOfAJobStartsTheRightFollowUp() throws Exception {
        JobId parent = job(Map.of("endless", true));
        as(owner).body(JobExamples.FOLLOW_UP).when().post(path(parent)).then().statusCode(201)
                .body("status", equalTo("WAITING")).body("id", notNullValue()).body("createdAt", notNullValue())
                .body("$", not(hasKey("startedJobId")));
        as(owner).body(JobExamples.FOLLOW_UP_CANCELLED).when().post(path(parent)).then().statusCode(201);
        orchestrator.cancel(parent);

        List<PostProcessTask> all = decided(parent);
        assertEquals(List.of(State.SKIPPED, State.STARTED), all.stream().map(PostProcessTask::state).toList());
        Job followUp = jobs.find(all.get(1).startedJobId()).orElseThrow();
        assertEquals(Map.of("text", "The first job was cancelled"), followUp.payload());
        assertEquals(NAMES.get(0), followUp.createdBy());
        assertEquals("c0ffee", followUp.correlationId());
        assertEquals(JobStatus.COMPLETED, waitForEnd(followUp.id()));
        as(owner).when().get(path(parent)).then().statusCode(200).body("status", contains("SKIPPED", "STARTED"))
                .body("[1].startedJobId", equalTo(followUp.id().toString()));
    }

    @Test
    void aJobThatHasAlreadyEndedStartsItAtOnce() throws Exception {
        JobId parent = job(Map.of());
        waitForEnd(parent);
        as(owner).body("{\"jobType\":\"TEST_ECHO\"}").when().post(path(parent)).then().statusCode(201)
                .body("onStatus", equalTo("COMPLETED")).body("status", equalTo("STARTED"))
                .body("startedJobId", notNullValue());
        as(owner).body(JobExamples.FOLLOW_UP_CANCELLED).when().post(path(parent)).then().statusCode(201)
                .body("status", equalTo("SKIPPED"));
    }

    /** The job ends while follow-ups are being attached: each one starts, and none twice. */
    @Test
    void noFollowUpIsLostOrStartedTwice() throws Exception {
        for (int round = 0; round < 10; round++) {
            JobId parent = job(Map.of());
            for (int i = 0; i < 4; i++) {
                followUps.add(NAMES.get(0), false, parent, JobType.TEST_ECHO, Map.of(), JobStatus.COMPLETED);
            }
            assertTrue(decided(parent).stream().allMatch(task -> task.state() == State.STARTED));
        }
        assertEquals(10 + 40, ownJobs().size());
    }

    @Test
    void whatTheLastRunLeftBehindIsStarted() throws Exception {
        JobId parent = job(Map.of());
        waitForEnd(parent);
        long id = tasks.save(parent, JobType.TEST_ECHO, Map.of(), JobStatus.COMPLETED, Instant.now());
        followUps.startLeftBehind();
        assertEquals(State.STARTED, tasks.find(id).orElseThrow().state());
    }

    @Test
    void onlyTheOwnerAndAnAdminAttach() {
        JobId parent = job(Map.of("endless", true));
        as(stranger).body(JobExamples.FOLLOW_UP).when().post(path(parent)).then().statusCode(404);
        as(stranger).when().get(path(parent)).then().statusCode(404);
        as(admin).body(JobExamples.FOLLOW_UP).when().post(path(parent)).then().statusCode(201);
        as(owner).when().get(path(parent)).then().statusCode(200).body("size()", equalTo(1));
        as(owner).when().get(path("42")).then().statusCode(404);
        TestAuth.givenAs("VIEWER").when().get(path(parent)).then().statusCode(403);
        RestAssured.given().when().get(path(parent)).then().statusCode(401);
    }

    @Test
    void aWrongFollowUpIsRefused() {
        JobId parent = job(Map.of("endless", true));
        as(owner).body("{\"jobType\":\"TEST_ECHO\",\"onStatus\":\"RUNNING\"}").when().post(path(parent)).then()
                .statusCode(400).body("details[0].field", equalTo("onStatus"));
        as(owner).body("{}").when().post(path(parent)).then().statusCode(400);
        as(owner).body("{\"jobType\":\"TEST_ECHO\",\"payload\":{\"wrong\":1}}").when().post(path(parent)).then()
                .statusCode(400);
        as(owner).body("{\"jobType\":\"MODELFORGE_TRAIN\"}").when().post(path(parent)).then().statusCode(409)
                .body("code", equalTo("CAPABILITY_NOT_SUPPORTED"));
        as(owner).when().get(path(parent)).then().statusCode(200).body("size()", equalTo(0));
    }

    @Test
    void swaggerShowsItWithTheJobs() {
        String path = "paths.'/stackflow/api/v1/jobs/{jobId}/post-process-tasks'.";
        RestAssured.given().queryParam("format", "json").when().get("/q/openapi").then().statusCode(200)
                .body(path + "post.tags", contains("Jobs")).body(path + "get.tags", contains("Jobs"))
                .body("tags.findAll { it.name == 'Jobs' }.size()", equalTo(1))
                .body(path + "post.requestBody.content.'application/json'.examples.completed.value.jobType",
                        equalTo("TEST_ECHO"));
    }
}
