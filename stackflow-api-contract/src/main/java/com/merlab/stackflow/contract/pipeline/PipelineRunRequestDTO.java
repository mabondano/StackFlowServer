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
package com.merlab.stackflow.contract.pipeline;

import com.merlab.stackflow.contract.scenario.ScenarioDTO;
import com.merlab.stackflow.contract.scenario.ScenarioEntityDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * Runs the pipeline of a project without a scenario, for the Run button of a workspace: body of
 * {@code POST /projects/{id}/pipeline/runs} (DISENO_GSM §6). Every field is optional. The answer is an
 * {@code ML_PIPELINE} job; its result is a {@link PipelineRunResultDTO}.
 *
 * <p>It runs what is saved, so save the pipeline first.</p>
 *
 * <p>Example: {@code {"version":3,"data":[{"ref":"signal:12","role":"input"}],"config":{"cutoff":0.2}}}</p>
 *
 * @param version       version to run; the one in use when missing
 * @param data          stored data for the stack, in order; the last one is on top
 * @param config        named values for the program, see {@link ScenarioDTO#config()}
 * @param stackSnapshot values written here, below {@code data}; references go into {@code data}
 * @param batch         to calculate long data in parts; without it, everything at once
 */
public record PipelineRunRequestDTO(
        @Min(1) Integer version,
        @Size(max = ScenarioDTO.MAX_DATA) List<@NotNull @Valid ScenarioEntityDTO> data,
        Map<@Pattern(regexp = ScenarioDTO.CONFIG_NAME_PATTERN) String, @NotNull Object> config,
        @Size(max = ScenarioDTO.MAX_SNAPSHOT_ELEMENTS) List<@NotNull @Valid StackElementDTO> stackSnapshot,
        @Valid BatchConfigDTO batch) {
}
