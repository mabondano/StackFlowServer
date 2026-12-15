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
package com.merlab.stackflow.adapter.jakarta.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.scenario.ScenarioBatchRunDTO;
import com.merlab.stackflow.contract.scenario.ScenarioBatchRunRequestDTO;
import com.merlab.stackflow.contract.scenario.ScenarioCompareDTO;
import com.merlab.stackflow.contract.scenario.ScenarioDifferenceDTO;
import com.merlab.stackflow.contract.scenario.ScenarioRunDTO;
import com.merlab.stackflow.contract.scenario.ScenarioSkippedDTO;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.pipeline.PipelineRun.UsedData;
import com.merlab.stackflow.scenario.Comparison;
import com.merlab.stackflow.scenario.Comparison.Difference;
import com.merlab.stackflow.scenario.Revision;
import com.merlab.stackflow.scenario.SavedRun;
import com.merlab.stackflow.scenario.ScenarioReadiness;
import com.merlab.stackflow.scenario.ScenarioReadiness.State;
import com.merlab.stackflow.scenario.ScenarioRunOrder;
import com.merlab.stackflow.scenario.ScenarioRunService.Batch;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link ScenarioRunMapper} (GSM6.3). */
class ScenarioRunMapperTest {

    private static final Instant NOON = Instant.parse("2026-12-15T12:00:00Z");

    @Test
    void aCompletedRun() {
        ScenarioRunDTO run = ScenarioRunMapper.toDTO(new SavedRun(17, 5, "job", "COMPLETED", 1L, 4L, 3, "FIXED",
                List.of(PipelineStep.of(StepKind.RPN, "norm")), Map.of("cutoff", 0.2),
                List.of(new UsedData("signal:12", "ab")), List.of(Map.of("type", "SIGNAL", "value", List.of(0.5, "NaN"))),
                Map.of("mse", 0.5), null, null, NOON, NOON));
        assertEquals("norm", run.steps().get(0).operation());
        assertEquals("signal:12", run.data().get(0).ref());
        assertEquals(List.of(0.5, "NaN"), run.outputs().get(0).value());
        assertNull(run.error());
        assertEquals("2026-12-15T12:00:00Z", run.finishedAt());
    }

    @Test
    void aFailedRun() {
        ScenarioRunDTO run = ScenarioRunMapper.toDTO(new SavedRun(17, 5, null, "FAILED", null, null, null, null, List.of(),
                Map.of(), List.of(), null, Map.of(), "SERVER_RESTART", null, NOON, null));
        assertEquals(500, run.error().status());
        assertEquals("SERVER_RESTART", run.error().message());
        assertNull(run.outputs());
        assertNull(run.finishedAt());
    }

    @Test
    void whatWasSkipped() {
        ScenarioBatchRunDTO answer = ScenarioRunMapper.toDTO(null, new Batch(List.of(5L), List.of(
                new ScenarioReadiness(6, State.NOT_READY, List.of(new ErrorDetail("projectId", "x")), null, null),
                new ScenarioReadiness(99, State.NOT_FOUND, List.of(), null, null))));
        assertEquals(List.of(5L), answer.accepted());
        assertEquals(List.of(new ScenarioSkippedDTO(6L, "NOT_READY", List.of("projectId")),
                new ScenarioSkippedDTO(99L, "NOT_FOUND", List.of())), answer.skipped());
    }

    @Test
    void aComparison() {
        Comparison comparison = new Comparison(17, 23, 1, List.of(new Difference("metrics.mse", 1.0, 1.5, 0.5)),
                List.of("config"), 0.1);
        ScenarioCompareDTO answer = ScenarioRunMapper.toDTO(comparison);
        assertEquals(new ScenarioCompareDTO(17L, 23L, false, 1, List.of(new ScenarioDifferenceDTO("metrics.mse", 1.0, 1.5,
                0.5)), List.of("config"), 0.1), answer);
        assertEquals(answer, new ObjectMapper().convertValue(comparison.toMap(), ScenarioCompareDTO.class),
                "a job stores the same");
    }

    @Test
    void bothSidesAgree() {
        assertEquals(ScenarioCompareDTO.MAX_DIFFERENCES, Comparison.MAX_DIFFERENCES);
        assertEquals(ScenarioCompareDTO.DEFAULT_TOLERANCE, Comparison.DEFAULT_TOLERANCE);
        assertEquals(Revision.FIXED, ScenarioRunMapper.toRevision(null));
        assertEquals(Revision.LATEST, ScenarioRunMapper.toRevision("LATEST"));
        assertEquals(ScenarioBatchRunRequestDTO.MAX_SCENARIOS, ScenarioRunOrder.MAX_SCENARIOS);
    }
}
