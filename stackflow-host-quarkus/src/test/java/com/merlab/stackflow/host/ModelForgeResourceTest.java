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
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

import com.merlab.stackflow.application.ml.UnavailableModelForge;
import com.merlab.stackflow.domain.error.UpstreamTimeoutException;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.ml.ForgeModel;
import com.merlab.stackflow.domain.ml.ForgeStatus;
import com.merlab.stackflow.ports.ModelForgePort;
import io.quarkus.test.junit.QuarkusMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@code /modelforge} (H3.4): as it is in the tests, without ModelForge, and with a simulated one. */
@QuarkusTest
class ModelForgeResourceTest {

    private static final String STATUS = "/api/v1/modelforge/status";
    private static final String MODELS = "/api/v1/modelforge/models";

    /**
     * A ModelForge with one model, or with {@code null} one that does not answer. It extends the default bean, because
     * Quarkus only accepts a mock of the same class.
     */
    private static ModelForgePort simulated(ForgeModel model) {
        return new UnavailableModelForge() {
            @Override
            public ForgeStatus status() {
                return new ForgeStatus(true, model != null, model == null ? null : "0.1.0",
                        model == null ? "ModelForge did not answer in time" : null, Instant.parse("2026-12-16T12:00:00.5Z"));
            }

            @Override
            public List<ForgeModel> models() {
                if (model == null) {
                    throw new UpstreamTimeoutException(ENGINE, "ModelForge did not answer in time", null);
                }
                return List.of(model);
            }

            @Override
            public EngineHealth health() {
                return EngineHealth.of(ENGINE, model == null ? HealthState.DOWN : HealthState.UP);
            }
        };
    }

    @Test
    void withoutModelForgeTheStatusSaysSoAndTheListGives503() {
        given().when().get(STATUS).then().statusCode(200)
                .body("installed", equalTo(false))
                .body("reachable", equalTo(false))
                .body("message", notNullValue())
                .body("checkedAt", notNullValue());
        given().when().get(MODELS).then().statusCode(503)
                .body("code", equalTo("ENGINE_NOT_INSTALLED"))
                .body("details[0].message", equalTo("modelforge"));
    }

    @Test
    void showsTheModelsOfTheMacMini() {
        QuarkusMock.installMockForType(simulated(new ForgeModel("text-to-sql", 1, "Questions to SQL", "READY", null,
                "LoRA", null, 1_200_000_000L, null, null, Map.of("validSql", 0.93), List.of("PegasusRAG"), null)),
                ModelForgePort.class);
        given().when().get(STATUS).then().statusCode(200)
                .body("reachable", equalTo(true))
                .body("version", equalTo("0.1.0"))
                .body("checkedAt", equalTo("2026-12-16T12:00:00Z"));
        given().when().get(MODELS).then().statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].name", equalTo("text-to-sql"))
                .body("[0].sizeBytes", equalTo(1_200_000_000))
                .body("[0].metrics.validSql", equalTo(0.93f))
                .body("[0].usedBy[0]", equalTo("PegasusRAG"))
                .body("[0]", not(hasKey("notes")));
    }

    @Test
    void aMacMiniThatDoesNotAnswerDoesNotBringTheServerDown() {
        QuarkusMock.installMockForType(simulated(null), ModelForgePort.class);
        given().when().get(STATUS).then().statusCode(200).body("reachable", equalTo(false));
        given().when().get(MODELS).then().statusCode(504).body("code", equalTo("UPSTREAM_TIMEOUT"));
        given().when().get("/api/v1/health/ready").then().statusCode(200).body("status", equalTo("DEGRADED"));
    }

    @Test
    void needsALogin() {
        RestAssured.given().when().get(STATUS).then().statusCode(401);
        RestAssured.given().when().get(MODELS).then().statusCode(401);
    }
}
