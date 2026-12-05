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
package com.merlab.stackflow.contract.rag;

import jakarta.validation.constraints.NotBlank;

/**
 * A problem reported by the engine while answering, an item of {@link RagResponseDTO#errors()}: its warnings and,
 * if the run stopped, the reason. An answer can carry errors and still be a success (warnings).
 *
 * <p>This is not the API error ({@code ErrorDTO}): the request itself succeeded (200), and these are
 * engine-level messages.</p>
 *
 * <p>Example: {@code {"code":"LOW_RECALL","message":"only 1 source above threshold","severity":"WARNING"}}</p>
 *
 * @param code     engine code
 * @param message  readable text
 * @param severity as the engine gives it, e.g. {@code WARNING} or {@code ERROR}
 */
public record RagErrorDTO(
        @NotBlank String code,
        @NotBlank String message,
        @NotBlank String severity) {
}
