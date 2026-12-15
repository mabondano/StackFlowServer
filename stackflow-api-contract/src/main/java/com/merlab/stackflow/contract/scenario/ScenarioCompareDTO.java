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

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Comparison of two runs of a scenario: {@code GET /scenarios/{id}/runs/{a}/compare/{b}?tolerance=}, and what
 * the regression job ({@code SCENARIO_REGRESSION}) stores for each golden scenario. Response only.
 *
 * <p>The runs are compared on their {@link ScenarioRunDTO#outputs() outputs} (element by element: type and
 * value) and their {@link ScenarioRunDTO#metrics() metrics}. Two numbers are equal when
 * {@code |a - b| <= tolerance}; everything else must match exactly. {@code tolerance} is optional in the query
 * ({@value #DEFAULT_TOLERANCE} when missing) and is echoed here.</p>
 *
 * <p>{@code differences} lists at most {@value #MAX_DIFFERENCES} of them, in path order;
 * {@code differenceCount} says how many there are in total. {@code equal} is {@code differenceCount == 0}.</p>
 *
 * <p>Example: {@code {"runA":17,"runB":23,"equal":false,"differenceCount":1,
 * "differences":[{"path":"metrics.inertia","a":12.4,"b":12.9,"delta":0.5}],"changed":["config"],"tolerance":1.0E-9}}</p>
 *
 * @param runA            first run (the reference in a regression)
 * @param runB            second run
 * @param equal           whether no difference was found within the tolerance
 * @param differenceCount how many differences there are in total
 * @param differences     the first {@value #MAX_DIFFERENCES} differences
 * @param changed         what was not the same before they ran: {@code program}, {@code config}, {@code data};
 *                        then different results may be right
 * @param tolerance       absolute tolerance used for numbers
 */
public record ScenarioCompareDTO(
        @NotNull @Positive Long runA,
        @NotNull @Positive Long runB,
        boolean equal,
        @PositiveOrZero int differenceCount,
        @NotNull @Size(max = MAX_DIFFERENCES) List<@NotNull @Valid ScenarioDifferenceDTO> differences,
        @NotNull List<@NotNull @Pattern(regexp = CHANGED_PATTERN) String> changed,
        @NotNull @PositiveOrZero Double tolerance) {

    /** Tolerance when the query does not give one. */
    public static final double DEFAULT_TOLERANCE = 1e-9;

    /** Most differences listed in one comparison. */
    public static final int MAX_DIFFERENCES = 100;

    /** Accepts exactly one of {@code changed}. */
    public static final String CHANGED_PATTERN = "program|config|data";

    /** Whether there are more differences than the ones listed. */
    public boolean truncated() {
        return differences != null && differenceCount > differences.size();
    }
}
