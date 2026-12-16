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

import com.merlab.stackflow.contract.job.ScheduleExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code /schedules} (D6.4) with real users. Nothing here waits for a timer: {@code SchedulesIT} does. */
@QuarkusTest
class ScheduleResourceTest {

    private static final String PATH = "/api/v1/schedules";
    private static final String USERS = "/api/v1/users";
    private static final String PASSWORD = "Schedule-Test-2026";
    private static final List<String> NAMES = List.of("schedule-api-owner", "schedule-api-stranger", "schedule-api-admin");

    @Inject
    EntityManager em;

    private String owner;
    private String stranger;
    private String admin;

    @BeforeEach
    void createUsers() {
        deleteUsers();
        owner = login(NAMES.get(0), "ANALYST");
        stranger = login(NAMES.get(1), "ANALYST");
        admin = login(NAMES.get(2), "ADMIN");
    }

    /** Their schedules go with them. */
    @AfterEach
    void deleteUsers() {
        em.createQuery("SELECT u.id FROM Users u WHERE u.username IN :names", Number.class).setParameter("names", NAMES)
                .getResultList()
                .forEach(id -> TestAuth.given().when().delete(USERS + "/" + id).then().statusCode(204));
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

    private static String created(String token, String body) {
        int id = as(token).body(body).when().post(PATH).then().statusCode(201).extract().path("id");
        return PATH + "/" + id;
    }

    @Test
    void theLifeOfASchedule() {
        String one = created(owner, ScheduleExamples.CREATE_DAILY);
        as(owner).when().get(one).then().statusCode(200).body("name", equalTo("Good morning"))
                .body("cron", equalTo("0 8 * * *")).body("jobType", equalTo("TEST_ECHO"))
                .body("payload.text", equalTo("Good morning")).body("enabled", equalTo(true))
                .body("nextFireAt", notNullValue()).body("$", not(hasKey("lastFireAt")));
        as(owner).body(ScheduleExamples.UPDATE).when().put(one).then().statusCode(200)
                .body("cron", equalTo("30 6 * * 1-5")).body("name", equalTo("Good morning, weekdays"));

        String token = "Bearer " + owner;
        RestAssured.given().header("Authorization", token).when().post(one + "/pause").then().statusCode(200)
                .body("enabled", equalTo(false)).body("$", not(hasKey("nextFireAt")));
        as(owner).when().post(one + "/pause").then().statusCode(200).body("enabled", equalTo(false));
        RestAssured.given().header("Authorization", token).when().post(one + "/resume").then().statusCode(200)
                .body("enabled", equalTo(true)).body("nextFireAt", notNullValue())
                .body("cron", equalTo("30 6 * * 1-5"));

        String answer = as(owner).when().get(one).then().statusCode(200).extract().asString();
        as(owner).body(answer).when().put(one).then().statusCode(200); // what GET gives, PUT takes
        as(owner).when().delete(one).then().statusCode(204);
        as(owner).when().get(one).then().statusCode(404).body("code", equalTo("NOT_FOUND"));
        as(owner).when().delete(one).then().statusCode(404);
    }

    @Test
    void everybodySeesOnlyTheirOwn() {
        String one = created(owner, ScheduleExamples.CREATE_DAILY);
        created(stranger, "{\"name\":\"Other\",\"cron\":\"0 9 * * *\",\"jobType\":\"TEST_ECHO\",\"enabled\":false}");
        as(owner).when().get(PATH).then().statusCode(200).body("name", contains("Good morning"));
        as(stranger).when().get(PATH).then().statusCode(200).body("name", contains("Other"))
                .body("enabled", contains(false));
        as(admin).when().get(PATH).then().statusCode(200).body("findAll { it.name in ['Good morning', 'Other'] }.size()",
                equalTo(2));

        as(stranger).when().get(one).then().statusCode(404);
        as(stranger).body(ScheduleExamples.UPDATE).when().put(one).then().statusCode(404);
        as(stranger).when().post(one + "/pause").then().statusCode(404);
        as(stranger).when().post(one + "/resume").then().statusCode(404);
        as(stranger).when().delete(one).then().statusCode(404);
        as(admin).when().post(one + "/pause").then().statusCode(200);
        as(owner).when().get(one).then().body("enabled", equalTo(false));
        TestAuth.givenAs("VIEWER").when().get(PATH).then().statusCode(403);
        RestAssured.given().when().get(PATH).then().statusCode(401);
    }

    @Test
    void wrongRequestsAreRefused() {
        refused("{\"name\":\"x\",\"cron\":\"0 24 * * *\",\"jobType\":\"TEST_ECHO\"}", 400, "details[0].field", "cron");
        refused("{\"name\":\"x\",\"cron\":\"every day\",\"jobType\":\"TEST_ECHO\"}", 400, "details[0].field", "cron");
        refused("{\"cron\":\"0 8 * * *\",\"jobType\":\"TEST_ECHO\"}", 400, "details[0].field", "name");
        refused("{\"name\":\"x\",\"cron\":\"0 8 * * *\",\"jobType\":\"COFFEE\"}", 400, "details[0].field", "jobType");
        refused("{\"name\":\"x\",\"cron\":\"0 8 * * *\",\"jobType\":\"TEST_ECHO\",\"payload\":{\"wrong\":1}}", 400, "code",
                "VALIDATION_FAILED");
        refused("{\"name\":\"x\",\"cron\":\"0 8 * * *\",\"jobType\":\"MODELFORGE_TRAIN\"}", 409, "code",
                "CAPABILITY_NOT_SUPPORTED");
        as(owner).when().get(PATH).then().statusCode(200).body("size()", equalTo(0));
    }

    private void refused(String body, int status, String field, String value) {
        as(owner).body(body).when().post(PATH).then().statusCode(status).body(field, equalTo(value));
    }

    @Test
    void swaggerShowsItWithExamplesButWithoutAnId() {
        String path = "paths.'/stackflow/api/v1/schedules";
        RestAssured.given().queryParam("format", "json").when().get("/q/openapi").then().statusCode(200)
                .body(path + "'.post.tags", contains("Schedules"))
                .body(path + "'.post.requestBody.content.'application/json'.examples.daily.value.cron", equalTo("0 8 * * *"))
                .body(path + "/{id}'.put.parameters[0]", not(hasKey("example")))
                .body(path + "/{id}'.delete.parameters[0]", not(hasKey("example")))
                .body(path + "/{id}/pause'.post", not(hasKey("requestBody")));
    }
}
