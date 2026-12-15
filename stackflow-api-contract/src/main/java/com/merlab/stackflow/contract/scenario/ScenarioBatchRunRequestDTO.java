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

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Runs many scenarios with one request: body of {@code POST /scenarios/runs} (DISENO_GSM §6). The answer is a
 * {@link ScenarioBatchRunDTO}.
 *
 * <p>Example: {@code {"scenarioIds":[5,6,99],"revision":"FIXED"}}</p>
 *
 * @param scenarioIds the scenarios, 1 to {@value #MAX_SCENARIOS}; an id given twice counts once
 * @param revision    see {@link ScenarioRunRequestDTO}; {@code FIXED} when missing
 */
public record ScenarioBatchRunRequestDTO(
        @NotEmpty @Size(max = MAX_SCENARIOS) List<@NotNull @Positive Long> scenarioIds,
        @Pattern(regexp = ScenarioRunRequestDTO.REVISION_PATTERN) String revision) {

    /** Most scenarios in one request. */
    public static final int MAX_SCENARIOS = 500;
}
