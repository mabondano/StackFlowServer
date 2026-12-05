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
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * One entry of a run log, an item of {@link RunLogDTO#entries()} (reference shape {@code RunLogEntryResponse}).
 *
 * <p>Example: {@code {"seq":1,"timestamp":"2026-12-05T12:00:00.010Z","level":"INFO","operator":"retrieve",
 * "message":"4 sources"}}</p>
 *
 * @param seq       position in the log, from 1
 * @param timestamp when (ISO-8601); optional
 * @param level     log level as written, e.g. {@code INFO} or {@code WARN}
 * @param operator  flow operator that wrote it; optional
 * @param message   the text; may be empty
 */
public record RunLogEntryDTO(
        @Positive long seq,
        String timestamp,
        @NotBlank String level,
        String operator,
        @NotNull String message) {
}
