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
package com.merlab.stackflow.contract.merlynix;

import com.merlab.stackflow.contract.scenario.ScenarioDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * Body of {@code POST /merlynix/run}: a saved program, or its text.
 *
 * <p>Example: {@code {"code":"pipeline half\\n  input: x\\n  output: x / 2\\nend",
 * "inputs":[{"type":"SCALAR","value":5}]}}</p>
 *
 * @param programId a saved program; only without {@code code}
 * @param code      the text of a program; only without {@code programId}
 * @param inputs    one for each name of its line {@code input}, in that order: values, or a {@code ref} of your data
 * @param config    values for its lines {@code param}; optional
 */
public record MerlynixRunDTO(
        @Positive Long programId,
        @Size(min = 1, max = MerlynixProgramDTO.MAX_CODE) String code,
        @Size(max = ScenarioDTO.MAX_SNAPSHOT_ELEMENTS) List<@NotNull @Valid StackElementDTO> inputs,
        Map<@Pattern(regexp = ScenarioDTO.CONFIG_NAME_PATTERN) String, @NotNull Object> config) {
}
