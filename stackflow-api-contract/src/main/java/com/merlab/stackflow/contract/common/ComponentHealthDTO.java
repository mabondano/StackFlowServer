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
package com.merlab.stackflow.contract.common;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Health of one component: the database, an engine (merlabcore, pegasus, modelforge), a backend...
 *
 * <p>{@code NOT_INSTALLED} means an optional engine is not part of this installation; it is not a failure
 * (DISENO_CLASES_REST §4.6).</p>
 *
 * @param name   component name, e.g. {@code "database"}, {@code "merlabcore"}, {@code "pegasus"}
 * @param status {@code UP}, {@code DEGRADED}, {@code DOWN} or {@code NOT_INSTALLED}
 * @param detail optional explanation, e.g. why it is degraded
 */
public record ComponentHealthDTO(
        @NotBlank String name,
        @NotBlank @Pattern(regexp = "UP|DEGRADED|DOWN|NOT_INSTALLED") String status,
        String detail) {
}
