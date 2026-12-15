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
package com.merlab.stackflow.adapter.jakarta.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.contract.pipeline.BatchConfigDTO;
import com.merlab.stackflow.contract.pipeline.PipelineDTO;
import com.merlab.stackflow.contract.pipeline.PipelineRunRequestDTO;
import com.merlab.stackflow.contract.pipeline.PipelineStepDTO;
import com.merlab.stackflow.contract.scenario.ScenarioDTO;
import com.merlab.stackflow.contract.scenario.ScenarioEntityDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.pipeline.ConfigNames;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.pipeline.BatchConfig;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.pipeline.SavedPipeline;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link PipelineMapper} (GSM2.4). */
class PipelineMapperTest {

    private static final List<PipelineStepDTO> STEPS = List.of(PipelineStepDTO.of("RPN", "cutoff lpf"),
            new PipelineStepDTO("ALGORITHM", "com.merlab.signals.ml.KMeansProcessor2", Map.of("output", "state.labels")));

    @Test
    void aProgramGoesAndComesBack() {
        PipelineDefinition program = PipelineMapper.toProgram(PipelineDTO.request(STEPS));
        assertEquals(StepKind.ALGORITHM, program.steps().get(1).kind());
        Instant noon = Instant.parse("2026-12-15T12:00:00Z");
        assertEquals(new PipelineDTO(4L, 3, false, STEPS, null, "2026-12-15T12:00:00Z"),
                PipelineMapper.toDTO(new SavedPipeline(4, 3, false, program, null, noon)));
        assertEquals(PipelineStep.of(StepKind.RPN, "fft"), PipelineMapper.toProgram(
                PipelineDTO.request(List.of(PipelineStepDTO.of("RPN", " fft ")))).steps().get(0));
    }

    @Test
    void withoutAPipelineThereIsNoVersion() {
        PipelineDTO empty = PipelineMapper.toDTO(
                new SavedPipeline(4, null, false, new PipelineDefinition(List.of()), null, null));
        assertNull(empty.version());
        assertNull(empty.current());
    }

    @Test
    void aRunIsOptionalInEveryField() {
        PipelineRunRequest empty = new PipelineRunRequest(4, null, List.of(), Map.of(), List.of());
        assertEquals(empty, PipelineMapper.toRequest(4, null));
        assertEquals(empty, PipelineMapper.toRequest(4, new PipelineRunRequestDTO(null, null, null, null, null)));
        assertEquals(new PipelineRunRequest(4, 2, List.of("signal:12"), Map.of("k", 2),
                List.of(StackElement.scalar(7).withMeta("unit", "V")), new BatchConfig(50, 2, 1)),
                PipelineMapper.toRequest(4,
                new PipelineRunRequestDTO(2,
                        List.of(ScenarioEntityDTO.of("signal:12", "input")), Map.of("k", 2),
                        List.of(new StackElementDTO("SCALAR", null, 7, Map.of("unit", "V"))),
                        new BatchConfigDTO(50, 2, null))));
        assertThrows(ValidationFailedException.class, () -> PipelineMapper.toRequest(4, new PipelineRunRequestDTO(null,
                List.of(ScenarioEntityDTO.of("model:5", null)), null, null, null)));
        assertThrows(ValidationFailedException.class, () -> PipelineMapper.toRequest(4, new PipelineRunRequestDTO(null,
                null, null, null, new BatchConfigDTO(50, 50, null))));
    }

    /** The contract and the domain each have the rule; they cannot share it (DA-015). */
    @Test
    void bothSidesUseTheSameNames() {
        assertEquals(ScenarioDTO.CONFIG_NAME_PATTERN, ConfigNames.PATTERN);
    }
}
