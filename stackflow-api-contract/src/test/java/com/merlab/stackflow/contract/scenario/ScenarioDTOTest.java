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
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.pipeline.PipelineRunRequestDTO;
import com.merlab.stackflow.contract.pipeline.PipelineRunResultDTO;
import com.merlab.stackflow.contract.pipeline.PipelineStepDTO;
import com.merlab.stackflow.contract.pipeline.RunDataDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of the scenarios and of every way to run something (DISENO_GSM §4, §5 and §6). */
class ScenarioDTOTest {

    private static final String SHA = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";
    private static final String JOB = "0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48";
    private static final String NOON = "2026-12-15T12:00:00Z";
    private static final ScenarioEntityDTO VOICE = ScenarioEntityDTO.of("signal:12", "input");
    private static final StackElementDTO OUTPUT = StackElementDTO.ofValue("SIGNAL", List.of(0.5, 0.6));

    @Test
    void scenarioReadsTheDocumentedJson() {
        ScenarioDTO golden = new ScenarioDTO(5L, "Noisy voice", null, 4L, 3,
                List.of(new ScenarioEntityDTO(21L, "signal:12", "input", true)), Map.of("cutoff", 0.2), null, "READY",
                List.of(), true, 17L, 1L, NOON, NOON);
        String json = "{\"id\":5,\"name\":\"Noisy voice\",\"projectId\":4,\"pipelineVersion\":3,\"data\":[{\"id\":21,"
                + "\"ref\":\"signal:12\",\"role\":\"input\",\"available\":true}],\"config\":{\"cutoff\":0.2},"
                + "\"status\":\"READY\",\"missing\":[],\"golden\":true,\"goldenRunId\":17,\"createdBy\":1,"
                + "\"createdAt\":\"2026-12-15T12:00:00Z\",\"updatedAt\":\"2026-12-15T12:00:00Z\"}";
        assertEquals(golden, fromJson(json, ScenarioDTO.class));
        assertEquals(json, toJson(golden));
        assertValid(golden);
    }

    /** DA-015: it may be prepared before there is a program. */
    @Test
    void onlyTheNameIsNeeded() {
        assertValid(fromJson("{\"name\":\"Calm EURUSD\"}", ScenarioDTO.class));
        ScenarioDTO full = ScenarioDTO.request("Noisy voice", 4L, 3, List.of(VOICE),
                Map.of("cutoff", 0.2, "mode", "DEMO"));
        assertEquals(full, roundTrip(full, ScenarioDTO.class));
        assertValid(full);
    }

    @Test
    void scenarioFieldsAreChecked() {
        assertEquals(Set.of("id", "name", "projectId", "pipelineVersion", "status", "goldenRunId", "createdBy"),
                violatedFields(new ScenarioDTO(0L, "", null, -1L, 0, null, null, null, "DONE", null, null, 0L, 0L, null,
                        null)));
        assertEquals(Set.of("data"), violatedFields(ScenarioDTO.request("s", null, null,
                Collections.nCopies(ScenarioDTO.MAX_DATA + 1, VOICE), null)));
        assertEquals(Set.of("data[0].ref"), violatedFields(ScenarioDTO.request("s", null, null,
                List.of(ScenarioEntityDTO.of("signal:0", null)), null)));
    }

    @Test
    void namesOfTheConfigurationAreVariables() {
        assertValid(ScenarioDTO.request("s", null, null, null, Map.of("stackSize", 1, "k", List.of(1, 2), "a_1", true)));
        for (String name : List.of("stack", "1st", "two words", "$k", "")) {
            assertEquals(1, violatedFields(ScenarioDTO.request("s", null, null, null, Map.of(name, 1))).size(), name);
        }
    }

    @Test
    void entityRoundTripsAndIsChecked() {
        assertEquals(VOICE, roundTrip(VOICE, ScenarioEntityDTO.class));
        for (String ref : List.of("signal:12", "dataset:3", "file:7", "model:5")) {
            assertValid(ScenarioEntityDTO.of(ref, null));
        }
        assertEquals(Set.of("id", "ref", "role"),
                violatedFields(new ScenarioEntityDTO(0L, "pipeline:9", "r".repeat(101), null)));
    }

    @Test
    void completedRunReadsTheDocumentedJson() {
        ScenarioRunDTO run = new ScenarioRunDTO(17L, 5L, JOB, "COMPLETED", 1L, 4L, 3, "FIXED",
                List.of(PipelineStepDTO.of("RPN", "norm")), Map.of("cutoff", 0.2),
                List.of(new RunDataDTO("signal:12", SHA)), List.of(OUTPUT), Map.of(), null, NOON,
                "2026-12-15T12:00:01Z");
        String json = "{\"id\":17,\"scenarioId\":5,\"jobId\":\"" + JOB + "\",\"status\":\"COMPLETED\",\"userId\":1,"
                + "\"projectId\":4,\"pipelineVersion\":3,\"revision\":\"FIXED\",\"steps\":[{\"kind\":\"RPN\","
                + "\"operation\":\"norm\"}],\"config\":{\"cutoff\":0.2},\"data\":[{\"ref\":\"signal:12\",\"sha256\":\""
                + SHA + "\"}],\"outputs\":[{\"type\":\"SIGNAL\",\"value\":[0.5,0.6]}],\"metrics\":{},"
                + "\"startedAt\":\"2026-12-15T12:00:00Z\",\"finishedAt\":\"2026-12-15T12:00:01Z\"}";
        assertEquals(run, fromJson(json, ScenarioRunDTO.class));
        assertEquals(json, toJson(run));
        assertValid(run);
        assertTrue(run.finished());
    }

    @Test
    void runningAndInterruptedRuns() {
        ScenarioRunDTO running = run("RUNNING", null);
        assertEquals(running, roundTrip(running, ScenarioRunDTO.class));
        assertFalse(running.finished());
        ScenarioRunDTO restarted = run("FAILED", new ErrorDTO("SERVER_RESTART", 500,
                "The server was restarted while the job was running", null, null));
        assertEquals(restarted, roundTrip(restarted, ScenarioRunDTO.class));
        assertValid(restarted);
        assertTrue(restarted.finished());
        assertEquals(Set.of("status"), violatedFields(run("PENDING", null)));
    }

    private static ScenarioRunDTO run(String status, ErrorDTO error) {
        return new ScenarioRunDTO(18L, 5L, JOB, status, 1L, 4L, 3, "LATEST", List.of(), null, List.of(), null, null, error,
                NOON, null);
    }

    @Test
    void oneScenarioRunsTheFixedVersionUnlessAsked() {
        assertEquals("FIXED", fromJson("{}", ScenarioRunRequestDTO.class).revisionOrDefault());
        ScenarioRunRequestDTO latest = fromJson("{\"revision\":\"LATEST\"}", ScenarioRunRequestDTO.class);
        assertEquals("LATEST", latest.revisionOrDefault());
        assertValid(latest);
        assertEquals(Set.of("revision"), violatedFields(new ScenarioRunRequestDTO("NEWEST")));
    }

    @Test
    void manyScenariosSayWhichAreLeftOut() {
        ScenarioBatchRunRequestDTO request = fromJson("{\"scenarioIds\":[5,6,99],\"revision\":\"FIXED\"}",
                ScenarioBatchRunRequestDTO.class);
        assertEquals(new ScenarioBatchRunRequestDTO(List.of(5L, 6L, 99L), "FIXED"), request);
        assertValid(request);
        assertEquals(Set.of("scenarioIds"), violatedFields(new ScenarioBatchRunRequestDTO(List.of(), null)));
        assertEquals(Set.of("scenarioIds"), violatedFields(new ScenarioBatchRunRequestDTO(
                Collections.nCopies(ScenarioBatchRunRequestDTO.MAX_SCENARIOS + 1, 1L), null)));

        ScenarioBatchRunDTO answer = new ScenarioBatchRunDTO(
                new JobDTO(JOB, "ML_SCENARIO", "PENDING", NOON, null, null, null), List.of(5L),
                List.of(new ScenarioSkippedDTO(6L, "NOT_READY", List.of("projectId")),
                        new ScenarioSkippedDTO(99L, "NOT_FOUND", List.of())));
        String json = "{\"job\":{\"jobId\":\"" + JOB + "\",\"type\":\"ML_SCENARIO\",\"status\":\"PENDING\","
                + "\"createdAt\":\"2026-12-15T12:00:00Z\"},\"accepted\":[5],\"skipped\":[{\"scenarioId\":6,"
                + "\"reason\":\"NOT_READY\",\"missing\":[\"projectId\"]},{\"scenarioId\":99,"
                + "\"reason\":\"NOT_FOUND\",\"missing\":[]}]}";
        assertEquals(answer, fromJson(json, ScenarioBatchRunDTO.class));
        assertEquals(json, toJson(answer));
        assertValid(answer);
    }

    /** The Run button of a workspace: no scenario, and the result stays in the job. */
    @Test
    void aPipelineRunsWithoutAScenario() {
        PipelineRunRequestDTO request = fromJson("{\"version\":3,\"data\":[{\"ref\":\"signal:12\",\"role\":\"input\"}],"
                + "\"config\":{\"cutoff\":0.2}}", PipelineRunRequestDTO.class);
        assertEquals(new PipelineRunRequestDTO(3, List.of(VOICE), Map.of("cutoff", 0.2), null, null), request);
        assertValid(request);
        assertValid(fromJson("{}", PipelineRunRequestDTO.class));
        assertEquals(Set.of("version", "data[0].ref"), violatedFields(
                new PipelineRunRequestDTO(0, List.of(ScenarioEntityDTO.of("x", null)), null, null, null)));

        PipelineRunResultDTO result = new PipelineRunResultDTO(4L, 3, Map.of("cutoff", 0.2),
                List.of(new RunDataDTO("signal:12", SHA)), List.of(OUTPUT), Map.of(), List.of("signal:40"));
        assertEquals(result, roundTrip(result, PipelineRunResultDTO.class));
        assertValid(result);
        assertEquals(Set.of("ref", "sha256"), violatedFields(new RunDataDTO(" ", "ABC")));
    }
}
