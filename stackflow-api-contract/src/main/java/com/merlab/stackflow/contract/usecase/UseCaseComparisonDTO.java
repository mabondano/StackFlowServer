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
package com.merlab.stackflow.contract.usecase;

import com.merlab.stackflow.contract.scenario.ScenarioCompareDTO;
import com.merlab.stackflow.contract.scenario.ScenarioDifferenceDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * What a step {@code COMPARE} found between the results of two earlier steps, by the rules of {@link ScenarioCompareDTO}.
 * Response only.
 *
 * <p>Example: {@code {"equal":false,"differenceCount":1,"differences":[{"path":"outputs[0].value[3]","a":1.0,"b":1.5,
 * "delta":0.5}],"tolerance":0.001}}</p>
 *
 * @param equal           whether there is no difference within the tolerance
 * @param differenceCount how many there are in total
 * @param differences     the first {@value ScenarioCompareDTO#MAX_DIFFERENCES}; {@code a} is the first step of
 *                        {@code input}
 * @param tolerance       numbers that are not further apart are equal
 */
public record UseCaseComparisonDTO(
        boolean equal,
        @PositiveOrZero int differenceCount,
        @NotNull @Size(max = ScenarioCompareDTO.MAX_DIFFERENCES) List<@NotNull @Valid ScenarioDifferenceDTO> differences,
        @NotNull @PositiveOrZero Double tolerance) {
}
