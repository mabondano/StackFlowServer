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

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

/**
 * Response of {@code GET /rag/conversations/{sessionId}/messages?limit=} (reference shape
 * {@code ConversationMessagesResponse}).
 *
 * <p>{@code messages} holds the last {@code limit} messages, oldest first ({@value #DEFAULT_LIMIT} when not given,
 * at most {@value #MAX_LIMIT}); {@code total} is how many the conversation has. An unknown session gives an empty
 * list.</p>
 *
 * <p>Example: {@code {"sessionId":"s1","total":2,"messages":[{"index":0,"role":"user","content":"Hi"},
 * {"index":1,"role":"assistant","content":"Hello"}]}}</p>
 *
 * @param sessionId conversation id
 * @param total     messages in the conversation
 * @param messages  the last ones, oldest first
 */
public record ConversationMessagesDTO(
        @NotBlank String sessionId,
        @PositiveOrZero int total,
        @NotNull List<@NotNull @Valid ConversationMessageDTO> messages) {

    /** Messages returned when {@code limit} is not given. */
    public static final int DEFAULT_LIMIT = 50;

    /** Most messages one call returns. */
    public static final int MAX_LIMIT = 500;

    /** Whether older messages were left out. */
    public boolean truncated() {
        return messages != null && total > messages.size();
    }
}
