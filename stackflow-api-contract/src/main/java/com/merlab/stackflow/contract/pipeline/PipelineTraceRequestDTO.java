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
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * Body of {@code POST /projects/{id}/pipeline/trace}: steps to try, which are not saved, and what they need.
 *
 * <p>Example: {@code {"steps":[{"kind":"RPN","operation":"abs"}],"stackSnapshot":[{"type":"SCALAR","value":-2}]}}</p>
 *
 * @param steps         the steps, as in {@code PUT /projects/{id}/pipeline}
 * @param data          stored data for the stack, in order; the last one is on top
 * @param config        named values for the steps
 * @param stackSnapshot values written here, below {@code data}
 */
public record PipelineTraceRequestDTO(
        @NotEmpty @Size(max = PipelineDTO.MAX_STEPS) List<@NotNull @Valid PipelineStepDTO> steps,
        @Size(max = ScenarioDTO.MAX_DATA) List<@NotNull @Valid ScenarioEntityDTO> data,
        Map<@Pattern(regexp = ScenarioDTO.CONFIG_NAME_PATTERN) String, @NotNull Object> config,
        @Size(max = ScenarioDTO.MAX_SNAPSHOT_ELEMENTS) List<@NotNull @Valid StackElementDTO> stackSnapshot) {
}
