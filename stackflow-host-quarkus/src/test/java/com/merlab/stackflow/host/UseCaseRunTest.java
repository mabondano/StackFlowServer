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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.usecase.UseCaseExamples;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.scenario.SavedUseCaseRun;
import com.merlab.stackflow.scenario.UseCaseJobHandler;
import com.merlab.stackflow.scenario.UseCaseRunService;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link UseCaseJobHandler} (GSM11.3) with the real MerLabCore and the real database. */
@QuarkusTest
class UseCaseRunTest {

    private static final String USERS = "/api/v1/users";
    private static final String USE_CASES = "/api/v1/usecases";
    private static final String OWNER = "usecase-runner";
    private static final String PASSWORD = "Use-Case-Test-2026";

    @Inject
    UseCaseJobHandler handler;

    @Inject
    UseCaseRunService runs;

    private int user;
    private String token;
    private final List<String> events = new ArrayList<>();

    @BeforeEach
    void logIn() {
        user = TestAuth.given().contentType(ContentType.JSON).body("{\"username\":\"" + OWNER + "\",\"email\":\"" + OWNER
                + "@merlab.local\",\"password\":\"" + PASSWORD + "\",\"roles\":[\"ANALYST\"]}")
                .when().post(USERS).then().statusCode(201).extract().path("id");
        token = RestAssured.given().contentType(ContentType.JSON)
                .body("{\"username\":\"" + OWNER + "\",\"password\":\"" + PASSWORD + "\"}")
                .when().post("/api/v1/auth/login").then().statusCode(200).extract().path("token");
    }

    /** The use cases, the scenarios and the runs go with the user. */
    @AfterEach
    void deleteTheUser() {
        TestAuth.given().when().delete(USERS + "/" + user).then().statusCode(204);
    }

    private RequestSpecification owner() {
        return RestAssured.given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON);
    }

    private int created(String path, String body) {
        return owner().body(body).when().post(path).then().statusCode(201).extract().path("id");
    }

    /** @param stopAfter number of events after which somebody cancels the job */
    private JobResult run(long useCase, int stopAfter) {
        JobId job = JobId.create();
        return handler.execute(Map.of("useCaseId", useCase), new JobContext() {
            @Override
            public JobId jobId() {
                return job;
            }

            @Override
            public String username() {
                return OWNER;
            }

            @Override
            public String correlationId() {
                return null;
            }

            @Override
            public void emit(JobEvent event) {
                events.add(event.node() + " " + event.status() + " " + event.message());
            }

            @Override
            public boolean isCancellationRequested() {
                return events.size() >= stopAfter;
            }
        });
    }

    private SavedUseCaseRun last(long useCase) {
        return runs.history(OWNER, false, useCase, 0, 1).get(0);
    }

    private static List<String> states(SavedUseCaseRun run) {
        return run.steps().stream().map(SavedUseCaseRun.Step::status).toList();
    }

    @Test
    void theExampleRuns() {
        long id = created(USE_CASES, UseCaseExamples.CREATE_STEPS);
        runs.check(OWNER, false, id);
        JobResult result = run(id, 99);
        assertTrue(result.success(), result.errorMessage());
        SavedUseCaseRun run = last(id);
        assertEquals(Map.of("useCaseId", id, "runId", run.id(), "status", "COMPLETED"), result.value());
        assertEquals("COMPLETED normalized " + user + " {window=3}",
                run.status() + " " + run.output() + " " + run.userId() + " " + run.config());
        assertEquals(List.of("COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED"), states(run));
        assertEquals("SIGNAL", run.steps().get(2).outputs().get(0).get("type"));
        assertEquals(1, run.steps().get(2).outputs().size());
        assertNull(run.steps().get(2).comparison());
        assertEquals(false, run.steps().get(3).comparison().get("equal"));
        assertEquals(0.001, run.steps().get(3).comparison().get("tolerance"));
        assertNull(run.steps().get(3).outputs());
        assertNotNull(run.finishedAt());
        assertEquals("steps[0] STARTED wave", events.get(0));
        assertEquals("steps[2] COMPLETED normalized", events.get(5));
        assertEquals(8, events.size(), events.toString());
        assertThrows(NotFoundException.class, () -> runs.get(OWNER, false, id + 1, run.id()));
        assertEquals(run, runs.get(OWNER, false, id, run.id()));
    }

    @Test
    void theFirstFailureStopsItAndTheRestStays() {
        long id = created(USE_CASES, "{\"name\":\"x\",\"steps\":[{\"name\":\"a\",\"kind\":\"RPN\",\"operation\":\"3 4\"},"
                + "{\"name\":\"b\",\"kind\":\"RPN\",\"input\":[\"a\"],\"operation\":\"fft\"},"
                + "{\"name\":\"c\",\"kind\":\"RPN\",\"operation\":\"1 2 +\"}]}");
        JobResult result = run(id, 99);
        SavedUseCaseRun run = last(id);
        assertTrue(result.errorMessage().startsWith("Step b: "), result.errorMessage());
        assertEquals("FAILED " + result.errorCode() + " " + result.errorMessage(),
                run.status() + " " + run.errorCode() + " " + run.errorMessage());
        assertEquals(List.of("COMPLETED", "FAILED", "SKIPPED"), states(run));
        assertEquals(2, run.steps().get(0).outputs().size(), "both numbers stay");
        assertEquals(result.errorCode(), run.steps().get(1).errorCode());
    }

    @Test
    void aDraftDoesNotRun() {
        long id = created(USE_CASES, UseCaseExamples.CREATE_IDEA);
        assertEquals("steps", assertThrows(ConflictException.class, () -> runs.check(OWNER, false, id)).details().get(0)
                .field());
        assertEquals("CONFLICT", run(id, 99).errorCode());
        assertEquals("FAILED []", last(id).status() + " " + last(id).steps());
        assertEquals("NOT_FOUND", run(999_999_999, 99).errorCode());
        assertThrows(NotFoundException.class, () -> runs.check(OWNER, false, 999_999_999));
    }

    /** The end of the job closes the run; what was calculated stays. */
    @Test
    void aCancelledRunStops() {
        long id = created(USE_CASES, UseCaseExamples.CREATE_STEPS);
        run(id, 3);
        assertEquals("RUNNING", last(id).status());
        assertEquals(List.of("COMPLETED", "RUNNING", "PENDING", "PENDING"), states(last(id)));
    }

    /** Through the queue, so that the end of the job is real. */
    @Test
    void asAJob() throws Exception {
        long id = created(USE_CASES, UseCaseExamples.CREATE_STEPS);
        String job = owner().body("{\"type\":\"ML_USE_CASE\",\"payload\":{\"useCaseId\":" + id + "}}")
                .when().post("/api/v1/jobs").then().statusCode(202).extract().path("jobId");
        for (int i = 0; i < 100 && (runs.countHistory(OWNER, false, id) == 0 || last(id).finishedAt() == null); i++) {
            Thread.sleep(100);
        }
        assertEquals("COMPLETED " + job, last(id).status() + " " + last(id).jobId());
        owner().body("{\"type\":\"ML_USE_CASE\",\"payload\":{\"useCaseId\":0}}").when().post("/api/v1/jobs").then()
                .statusCode(400).body("details[0].field", equalTo("payload.useCaseId"));
    }
}
