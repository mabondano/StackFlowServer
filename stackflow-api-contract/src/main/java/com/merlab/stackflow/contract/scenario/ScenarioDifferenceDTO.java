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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * One place where two scenario runs differ, an item of {@link ScenarioCompareDTO#differences()}.
 *
 * <p>{@code path} points into the run: {@code outputs[0].value[3]}, {@code outputs[1].type},
 * {@code metrics.inertia}, or {@code outputs} itself when the stacks have a different depth. A side that has
 * nothing there is {@code null}.</p>
 *
 * <p>Example: {@code {"path":"metrics.inertia","a":12.4,"b":12.9,"delta":0.5}}</p>
 *
 * @param path  where the runs differ, at most 300 characters
 * @param a     value in the first run; {@code null} if missing there
 * @param b     value in the second run; {@code null} if missing there
 * @param delta {@code |a - b|} when both are numbers; otherwise {@code null}
 */
public record ScenarioDifferenceDTO(
        @NotBlank @Size(max = 300) String path,
        Object a,
        Object b,
        @PositiveOrZero Double delta) {
}
