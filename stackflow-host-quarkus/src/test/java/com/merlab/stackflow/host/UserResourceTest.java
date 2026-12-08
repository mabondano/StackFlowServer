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

import static com.merlab.stackflow.host.TestAuth.given;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

import com.merlab.stackflow.contract.user.UserExamples;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** {@code /users} (C2.3) in the running application, on stackflowdb_test. Every user it creates is deleted again. */
@QuarkusTest
class UserResourceTest {

    private static final String USERS = "/api/v1/users";

    private Integer created;

    @AfterEach
    void deleteCreatedUser() {
        if (created != null) {
            given().when().delete(USERS + "/" + created).then().statusCode(204);
        }
    }

    private int create(String body) {
        created = given().contentType(ContentType.JSON).body(body)
                .when().post(USERS)
                .then().statusCode(201)
                .extract().path("id");
        return created;
    }

    @Test
    void createReadListAndDelete() {
        int id = given().contentType(ContentType.JSON).body(UserExamples.CREATE)
                .when().post(USERS)
                .then()
                .statusCode(201)
                .header("Location", matchesPattern(".*/stackflow/api/v1/users/[0-9]+"))
                .body("username", equalTo("grace"))
                .body("roles", containsInAnyOrder("ANALYST"))
                .body("createdAt", matchesPattern("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9:]{8}Z"))
                .body(not(containsString("password")))
                .extract().path("id");
        created = id;
        given().when().get(USERS + "/" + id).then().statusCode(200).body("email", equalTo("grace.hopper@merlab.local"));
        given().when().get(USERS).then().statusCode(200).body("username", hasItem("grace"));
        given().when().delete(USERS + "/" + id).then().statusCode(204);
        created = null;
        given().when().get(USERS + "/" + id).then().statusCode(404).body("code", equalTo("NOT_FOUND"));
    }

    @Test
    void withoutRolesTheUserIsAViewer() {
        create(UserExamples.CREATE_VIEWER);
        given().when().get(USERS + "/" + created).then().body("roles", containsInAnyOrder("VIEWER"));
    }

    @Test
    void aTakenNameOrEmailIs409() {
        create(UserExamples.CREATE);
        given().contentType(ContentType.JSON).body(UserExamples.CREATE)
                .when().post(USERS)
                .then().statusCode(409).body("code", equalTo("CONFLICT"))
                .body("message", equalTo("Username already exists: grace"))
                .body("correlationId", notNullValue());
        given().contentType(ContentType.JSON)
                .body("{\"username\":\"grace2\",\"email\":\"grace.hopper@merlab.local\",\"password\":\"0123456789ab\"}")
                .when().post(USERS)
                .then().statusCode(409).body("message", equalTo("E-mail already in use: grace.hopper@merlab.local"));
    }

    @Test
    void anInvalidBodyIs400WithOneDetailPerField() {
        given().contentType(ContentType.JSON)
                .body("{\"username\":\"grace\",\"email\":\"not-an-email\",\"password\":\"short\"}")
                .when().post(USERS)
                .then()
                .statusCode(400)
                .body("code", equalTo("VALIDATION_FAILED"))
                .body("details.field", containsInAnyOrder("email", "password"));
        given().contentType(ContentType.JSON).body("{\"roles\":[\"ROOT\"]}")
                .when().put(USERS + "/1/roles")
                .then().statusCode(400).body("code", equalTo("VALIDATION_FAILED"));
    }

    @Test
    void updateAndRolesChangeOnlyWhatIsSent() {
        int id = create(UserExamples.CREATE);
        given().contentType(ContentType.JSON).body(UserExamples.UPDATE_EMAIL)
                .when().put(USERS + "/" + id)
                .then().statusCode(200)
                .body("email", equalTo("grace@navy.merlab.local"))
                .body("username", equalTo("grace"))
                .body("roles", containsInAnyOrder("ANALYST"));
        given().contentType(ContentType.JSON).body(UserExamples.ROLES)
                .when().put(USERS + "/" + id + "/roles")
                .then().statusCode(200).body("roles", containsInAnyOrder("ANALYST", "AUDITOR"))
                .body("email", equalTo("grace@navy.merlab.local"));
        given().contentType(ContentType.JSON).body(UserExamples.UPDATE_EMAIL)
                .when().put(USERS + "/999999999")
                .then().statusCode(404).body("code", equalTo("NOT_FOUND"));
    }

    /** A German browser (Accept-Language: de) still gets English messages (C3.3). */
    @Test
    void validationMessagesAreEnglishForEveryBrowser() {
        given().contentType(ContentType.JSON).header("Accept-Language", "de-DE,de;q=0.9")
                .body("{\"username\":\"linus\",\"email\":\"linus@merlab.local\",\"password\":\"short\"}")
                .when().post(USERS)
                .then().statusCode(400)
                .body("details[0].field", equalTo("password"))
                .body("details[0].message", equalTo("size must be between 10 and 200"));
    }
}
