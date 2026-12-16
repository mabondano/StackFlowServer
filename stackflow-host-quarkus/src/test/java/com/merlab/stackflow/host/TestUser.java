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

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** A user of the database for one test: a job belongs to one, so {@link TestAuth} is not enough. */
final class TestUser {

    private TestUser() {
    }

    /** Creates the user, gives the test its token and deletes it. */
    static void with(String name, List<String> roles, Consumer<String> test) {
        String login = "{\"username\":\"" + name + "\",\"password\":\"Rag-Test-2026\"";
        int id = TestAuth.given().contentType(ContentType.JSON)
                .body(login + ",\"email\":\"" + name + "@merlab.local\",\"roles\":"
                        + roles.stream().collect(Collectors.joining("\",\"", "[\"", "\"]")) + "}")
                .when().post("/api/v1/users").then().statusCode(201).extract().path("id");
        try {
            test.accept(RestAssured.given().contentType(ContentType.JSON).body(login + "}")
                    .when().post("/api/v1/auth/login").then().statusCode(200).extract().path("token"));
        } finally {
            TestAuth.given().when().delete("/api/v1/users/" + id).then().statusCode(204);
        }
    }
}
