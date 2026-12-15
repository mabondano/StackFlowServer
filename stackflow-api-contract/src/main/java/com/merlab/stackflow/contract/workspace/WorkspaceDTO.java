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
package com.merlab.stackflow.contract.workspace;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * A workspace ({@code /workspaces}, DA-015, DISENO_GSM §3): which object is open and how the screen looks. It points to
 * the object and never holds data or results. It is personal; several workspaces may open the same object.
 *
 * <p>Example: {@code {"id":7,"name":"Audio development","objectType":"PROJECT","objectId":4,
 * "uiState":{"layout":"Full editor","selectedNode":2},"objectAvailable":true,"createdAt":"2026-12-15T12:00:00Z",
 * "updatedAt":"2026-12-15T12:30:00Z"}}</p>
 *
 * @param id              workspace id; only in responses
 * @param name            name, at most 150 characters
 * @param objectType      {@code PROJECT}, {@code SCENARIO} or {@code USE_CASE}; {@code AGENT} and {@code MCP_SERVER} are
 *                        names for the future and are not accepted yet
 * @param objectId        id of the open object
 * @param uiState         state of the screen, free JSON of the frontend; the server limits its size and does not read it
 * @param objectAvailable {@code false} if the object was deleted or you may no longer see it; only in responses
 * @param createdAt       when it was created (ISO-8601); only in responses
 * @param updatedAt       when it was last changed (ISO-8601); only in responses
 */
public record WorkspaceDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Pattern(regexp = OBJECT_TYPE_PATTERN) String objectType,
        @NotNull @Positive Long objectId,
        Map<String, Object> uiState,
        Boolean objectAvailable,
        String createdAt,
        String updatedAt) {

    /** The kinds of object a workspace can open today. */
    public static final String OBJECT_TYPE_PATTERN = "PROJECT|SCENARIO|USE_CASE";

    /** Largest {@code uiState}, in bytes of JSON; checked by the server. */
    public static final int MAX_UI_STATE_BYTES = 262_144;

    /** A request body with only the fields a client sets. */
    public static WorkspaceDTO request(String name, String objectType, Long objectId, Map<String, Object> uiState) {
        return new WorkspaceDTO(null, name, objectType, objectId, uiState, null, null, null);
    }
}
