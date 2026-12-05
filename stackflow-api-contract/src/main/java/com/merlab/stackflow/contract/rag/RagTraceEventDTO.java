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
import jakarta.validation.constraints.PositiveOrZero;

/**
 * One operator run of the engine's flow, an item of {@link RagTraceDTO#events()}.
 *
 * <p>Example: {@code {"operator":"retrieve","type":"COMPLETED","durationMs":38}}</p>
 *
 * @param operator   operator name in the flow
 * @param type       event kind as the engine gives it, e.g. {@code COMPLETED} or {@code SKIPPED}
 * @param durationMs time the operator took, in milliseconds
 */
public record RagTraceEventDTO(
        @NotBlank String operator,
        @NotBlank String type,
        @PositiveOrZero long durationMs) {
}
