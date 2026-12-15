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
package com.merlab.stackflow.adapter.jakarta.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.merlab.stackflow.contract.scenario.ScenarioDifferenceDTO;
import com.merlab.stackflow.contract.usecase.UseCaseComparisonDTO;
import com.merlab.stackflow.contract.usecase.UseCaseRunDTO;
import com.merlab.stackflow.scenario.SavedUseCaseRun;
import com.merlab.stackflow.scenario.SavedUseCaseRun.Step;
import com.merlab.stackflow.scenario.UseCaseStep;
import com.merlab.stackflow.scenario.UseCaseStep.Kind;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link UseCaseRunMapper} (GSM11.4). */
class UseCaseRunMapperTest {

    private static final Instant NOON = Instant.parse("2026-12-15T12:00:00Z");

    private static UseCaseStep step(Kind kind) {
        return new UseCaseStep(kind.name(), kind, null, null, null, null, null);
    }

    @Test
    void everyStepKeepsWhatItHas() {
        SavedUseCaseRun run = new SavedUseCaseRun(9, 2, "job", "FAILED", null, Map.of("k", 3), "SAVE", List.of(
                new Step(step(Kind.SCENARIO), "COMPLETED", 17L, List.of(Map.of("type", "SCALAR", "value", 3.0)),
                        Map.of("mse", 0.5), List.of("signal:40"), null, null, null, NOON, NOON),
                new Step(step(Kind.COMPARE), "COMPLETED", null, null, null, null, Map.of("equal", false,
                        "differenceCount", 1, "differences", List.of(Map.of("path", "outputs[0].value", "a", 1, "b", 2,
                                "delta", 1)), "tolerance", 0), null, null, NOON, NOON),
                new Step(step(Kind.RPN), "FAILED", null, null, null, null, null, "CONFLICT", "no", NOON, NOON),
                new Step(step(Kind.SAVE), "SKIPPED", null, null, null, null, null, null, null, null, null)),
                "CONFLICT", "Step RPN: no", NOON, null);
        UseCaseRunDTO dto = UseCaseRunMapper.toDTO(run);
        assertEquals("9 2 job FAILED null {k=3} SAVE CONFLICT Step RPN: no 2026-12-15T12:00:00Z null", dto.id() + " "
                + dto.useCaseId() + " " + dto.jobId() + " " + dto.status() + " " + dto.userId() + " " + dto.config() + " "
                + dto.output() + " " + dto.error().code() + " " + dto.error().message() + " " + dto.startedAt() + " "
                + dto.finishedAt());
        assertEquals(3.0, dto.steps().get(0).outputs().get(0).value());
        assertEquals("17 {mse=0.5} [signal:40]", dto.steps().get(0).scenarioRunId() + " " + dto.steps().get(0).metrics()
                + " " + dto.steps().get(0).saved());
        assertEquals(new UseCaseComparisonDTO(false, 1, List.of(new ScenarioDifferenceDTO("outputs[0].value", 1, 2, 1.0)),
                0.0), dto.steps().get(1).comparison());
        assertEquals("CONFLICT", dto.steps().get(2).error().code());
        assertNull(dto.steps().get(3).startedAt());

        UseCaseRunDTO item = UseCaseRunMapper.toListItem(run);
        assertNull(item.steps().get(0).outputs());
        assertEquals(dto.steps().get(1), item.steps().get(1));
    }
}
