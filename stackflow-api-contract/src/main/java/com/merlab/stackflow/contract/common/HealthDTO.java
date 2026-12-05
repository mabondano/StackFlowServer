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

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.List;

/**
 * Body of {@code GET /health/live} and {@code GET /health/ready} (DISENO_CLASES_REST §5.5).
 *
 * <p>The overall status is only {@code UP}, {@code DEGRADED} or {@code DOWN}: an optional engine that is
 * {@code NOT_INSTALLED} shows up in its component, but does not lower the overall status.</p>
 *
 * @param status     overall status: {@code UP}, {@code DEGRADED} or {@code DOWN}
 * @param components status of each component (may be empty for the liveness check)
 */
public record HealthDTO(
        @NotBlank @Pattern(regexp = "UP|DEGRADED|DOWN") String status,
        List<@Valid ComponentHealthDTO> components) {
}
