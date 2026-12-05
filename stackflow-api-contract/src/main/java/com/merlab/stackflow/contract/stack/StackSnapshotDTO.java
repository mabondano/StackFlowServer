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
package com.merlab.stackflow.contract.stack;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Body of {@code GET /stack/sessions/{id}/snapshot}: the whole stack of a session at one moment, bottom first.
 *
 * <p>Example: {@code {"sessionId":"s-7f3a","elements":[{"type":"SIGNAL","ref":"signal:12"},
 * {"type":"SIGNAL","ref":"signal:31"}],"takenAt":"2026-12-05T12:05:00Z"}}</p>
 *
 * @param sessionId session id
 * @param elements  stack content, bottom first; empty if the stack is empty
 * @param takenAt   when the snapshot was taken, ISO-8601 text
 */
public record StackSnapshotDTO(
        @NotBlank String sessionId,
        @NotNull List<@NotNull @Valid StackElementDTO> elements,
        @NotBlank String takenAt) {
}
