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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.specification.RequestSpecification;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** M2.3: every endpoint of the OpenAPI document without a login, and those of the administration without the role. */
@QuarkusTest
class AccessTest {

    private static final Set<String> PUBLIC = Set.of("GET /stackflow/api/v1/health/live",
            "GET /stackflow/api/v1/health/ready", "POST /stackflow/api/v1/auth/login");
    private static final List<String> METHODS = List.of("get", "post", "put", "delete", "patch");

    private static Set<String> endpoints() {
        Map<String, Map<String, Object>> paths = RestAssured.given().queryParam("format", "json").when()
                .get("/q/openapi").then().statusCode(200).extract().path("paths");
        Set<String> all = new TreeSet<>();
        paths.forEach((path, item) -> item.keySet().stream().filter(METHODS::contains)
                .forEach(method -> all.add(method.toUpperCase() + " " + path)));
        return all;
    }

    private static int status(RequestSpecification who, String endpoint) {
        String[] parts = endpoint.split(" ");
        String path = parts[1].replaceFirst("/stackflow", "").replaceAll("\\{\\w+}", "1");
        return who.contentType("application/json").when().request(parts[0], path).statusCode();
    }

    @Test
    void nothingWithoutALogin() {
        Set<String> open = new TreeSet<>();
        Set<String> all = endpoints();
        assertTrue(all.size() > 150, all.toString());
        for (String endpoint : all) {
            if (status(RestAssured.given(), endpoint) != 401
                    || status(RestAssured.given().header("Authorization", "Bearer x.y.z"), endpoint) != 401) {
                open.add(endpoint);
            }
        }
        assertEquals(new TreeSet<>(PUBLIC), open);
    }

    @Test
    void theAdministrationIsForAdmins() {
        Set<String> open = new TreeSet<>();
        for (String endpoint : endpoints()) {
            boolean admin = endpoint.contains("/v1/admin/") || endpoint.contains("/v1/rag/factory/publications")
                    && endpoint.startsWith("POST");
            for (String role : List.of("VIEWER", "ANALYST", "AUDITOR")) {
                if (admin && status(TestAuth.givenAs(role), endpoint) != 403) {
                    open.add(role + " " + endpoint);
                }
            }
        }
        assertEquals(Set.of(), open);
    }

    @Test
    void aBrowserDoesNotGuessWhatAnAnswerIs() {
        assertEquals("nosniff", RestAssured.given().when().get("/api/v1/health/live").header("X-Content-Type-Options"));
    }
}
