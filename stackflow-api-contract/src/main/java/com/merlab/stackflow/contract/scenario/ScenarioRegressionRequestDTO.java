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

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Body of {@code POST /scenarios/golden/runs} (GSM7.4): runs all scenarios with a reference run and compares. The answer
 * is a {@link ScenarioBatchRunDTO}.
 *
 * <p>Example: {@code {"revision":"LATEST","tolerance":0.001}}</p>
 *
 * @param revision  see {@link ScenarioRunRequestDTO}; {@code FIXED} when missing
 * @param tolerance see {@link ScenarioCompareDTO}; {@value ScenarioCompareDTO#DEFAULT_TOLERANCE} when missing
 */
public record ScenarioRegressionRequestDTO(
        @Pattern(regexp = ScenarioRunRequestDTO.REVISION_PATTERN) String revision,
        @PositiveOrZero @DecimalMax(MAX_TOLERANCE) Double tolerance) {

    /** Any number, but not infinity. */
    public static final String MAX_TOLERANCE = "1.7976931348623157E308";

    /** {@code tolerance}, or the default when not given. */
    public double toleranceOrDefault() {
        return tolerance == null ? ScenarioCompareDTO.DEFAULT_TOLERANCE : tolerance;
    }
}
