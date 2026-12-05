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
package com.merlab.stackflow.contract.scenario;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link ScenarioDTO}, {@link ScenarioEntityDTO} and {@link ScenarioRunDTO}. */
class ScenarioDTOTest {

    private static final StackElementDTO DATASET = StackElementDTO.ofRef("DATASET", "dataset:3");

    @Test
    void scenarioReadsTheDocumentedJson() {
        ScenarioDTO golden = new ScenarioDTO(5L, "EURUSD H1 clusters", null, 4L, List.of(DATASET), Map.of("k", 3),
                true, 17L, "2026-12-05T12:00:00Z");
        String json = "{\"id\":5,\"name\":\"EURUSD H1 clusters\",\"projectId\":4,\"stackSnapshot\":[{\"type\":\"DATASET\","
                + "\"ref\":\"dataset:3\"}],\"parameters\":{\"k\":3},\"golden\":true,\"goldenRunId\":17,"
                + "\"createdAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(golden, fromJson(json, ScenarioDTO.class));
        assertEquals(json, toJson(golden));
        assertValid(golden);
    }

    @Test
    void requestRoundTrips() {
        ScenarioDTO request = ScenarioDTO.request("audio check", null,
                List.of(StackElementDTO.ofRef("SIGNAL", "signal:12"), StackElementDTO.ofValue("SCALAR", 0.5)), null);
        assertEquals(request, roundTrip(request, ScenarioDTO.class));
        assertValid(request);
        assertValid(ScenarioDTO.request("empty stack", null, List.of(), null));
    }

    @Test
    void scenarioFieldsAreChecked() {
        assertEquals(Set.of("id", "name", "projectId", "stackSnapshot", "goldenRunId"),
                violatedFields(new ScenarioDTO(0L, "", null, -1L, null, null, null, 0L, null)));
        assertEquals(Set.of("stackSnapshot"), violatedFields(ScenarioDTO.request("s", null,
                Collections.nCopies(ScenarioDTO.MAX_SNAPSHOT_ELEMENTS + 1, DATASET), null)));
        assertEquals(Set.of("stackSnapshot[0].ref"), violatedFields(ScenarioDTO.request("s", null,
                List.of(StackElementDTO.ofRef("DATASET", "dataset:0")), null)));
    }

    @Test
    void entityRoundTripsAndIsChecked() {
        ScenarioEntityDTO entity = new ScenarioEntityDTO(21L, "PIPELINE", 9L, "main");
        assertEquals(entity, fromJson("{\"id\":21,\"entityType\":\"PIPELINE\",\"entityId\":9,\"role\":\"main\"}",
                ScenarioEntityDTO.class));
        assertEquals(ScenarioEntityDTO.of("MODEL", 2, null),
                roundTrip(ScenarioEntityDTO.of("MODEL", 2, null), ScenarioEntityDTO.class));
        for (String type : ScenarioEntityDTO.ENTITY_TYPE_PATTERN.split("[|]")) {
            assertValid(ScenarioEntityDTO.of(type, 1, "input"));
        }
        assertEquals(Set.of("id", "entityType", "entityId", "role"),
                violatedFields(new ScenarioEntityDTO(0L, "JOB", null, "r".repeat(101))));
    }

    @Test
    void completedRunReadsTheDocumentedJson() {
        ScenarioRunDTO run = new ScenarioRunDTO(17L, 5L, "42", "COMPLETED", 1L,
                List.of(StackElementDTO.ofValue("VECTOR", List.of(0.12, 0.55, 0.33))), Map.of("inertia", 12.4), null,
                "2026-12-05T12:00:00Z", "2026-12-05T12:00:03Z");
        String json = "{\"id\":17,\"scenarioId\":5,\"jobId\":\"42\",\"status\":\"COMPLETED\",\"userId\":1,"
                + "\"outputs\":[{\"type\":\"VECTOR\",\"value\":[0.12,0.55,0.33]}],\"metrics\":{\"inertia\":12.4},"
                + "\"startedAt\":\"2026-12-05T12:00:00Z\",\"finishedAt\":\"2026-12-05T12:00:03Z\"}";
        assertEquals(run, fromJson(json, ScenarioRunDTO.class));
        assertEquals(json, toJson(run));
        assertValid(run);
        assertTrue(run.finished());
    }

    @Test
    void runningAndFailedRuns() {
        ScenarioRunDTO running = new ScenarioRunDTO(18L, 5L, "43", "RUNNING", null, null, null, null,
                "2026-12-05T12:01:00Z", null);
        assertEquals(running, roundTrip(running, ScenarioRunDTO.class));
        assertFalse(running.finished());
        ScenarioRunDTO failed = new ScenarioRunDTO(19L, 5L, "44", "FAILED", 1L, null, null,
                new ErrorDTO("SCENARIO_FAILED", 500, "dataset:3 not found", null, null), "2026-12-05T12:02:00Z",
                "2026-12-05T12:02:01Z");
        assertEquals(failed, roundTrip(failed, ScenarioRunDTO.class));
        assertValid(failed);
        assertEquals(Set.of("id", "scenarioId", "jobId", "status", "userId", "error.code"),
                violatedFields(new ScenarioRunDTO(null, 0L, " ", "DONE", 0L, null, null,
                        new ErrorDTO("", 500, "m", null, null), null, null)));
    }
}
