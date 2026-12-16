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
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@code HealthResource} and {@code InfoResource} (B4.2) in the running application. */
@QuarkusTest
class HealthInfoTest {

    @Test
    void liveIsUp() {
        given().when().get("/api/v1/health/live")
                .then()
                .statusCode(200)
                .contentType("application/json")
                .body("status", equalTo("UP"))
                .body("components", empty())
                .header("X-Correlation-Id", notNullValue());
    }

    /** C1.6: the database (stackflowdb_test) is a component, read from the Quarkus DataSource health check. */
    @Test
    void readyShowsTheDatabaseAndTheEngines() {
        given().when().get("/api/v1/health/ready")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"))
                .body("components.size()", equalTo(4))
                .body("components[0].name", equalTo("database"))
                .body("components[0].status", equalTo("UP"))
                .body("components[1].name", equalTo("merlabcore"))
                .body("components[1].status", equalTo("UP"))
                .body("components[2].name", equalTo("pegasus"))
                .body("components[2].status", equalTo("NOT_INSTALLED"))
                .body("components[3].name", equalTo("modelforge"))
                .body("components[3].status", equalTo("NOT_INSTALLED"));
    }

    @Test
    void infoShowsVersionAndBuildTime() {
        given().when().get("/api/v1/info")
                .then()
                .statusCode(200)
                .body("version", matchesPattern("[0-9]+[.][0-9]+[.][0-9]+.*"))
                .body("buildTime", matchesPattern("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z"))
                .body("engines.merlabcore", equalTo("UP"))
                .body("engines.pegasus", equalTo("NOT_INSTALLED"))
                .body("engines.modelforge", equalTo("NOT_INSTALLED"))
                .body("counts", equalTo(Map.of("rpnOperations", 41, "algorithms", 333, "examples", 273)));
    }
}
