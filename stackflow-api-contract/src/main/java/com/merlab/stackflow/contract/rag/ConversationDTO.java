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
 * Summary of one RAG conversation (a {@code sessionId} and its memory): {@code GET /rag/conversations/{sessionId}},
 * the response of {@code DELETE /rag/conversations/{sessionId}}, and the items of {@link ConversationListDTO}. Same
 * shape as the reference {@code ConversationResponse} (DISENO_CLASES_REST §3.2), own code.
 *
 * <p>Asking for an unknown session is not an error: the answer has {@code exists=false} and
 * {@code messageCount=0}. After a delete, {@code exists} is {@code false}. {@code memoryConfigured=false} means the
 * engine runs without conversation memory. Times are epoch milliseconds, as in the reference shape.
 * {@code state} comes from the engine and is not fixed here.</p>
 *
 * <p>Example: {@code {"sessionId":"s-2026-12-05-01","exists":true,"memoryConfigured":true,"messageCount":6,
 * "lastActivityEpochMs":1796472000000,"state":"ACTIVE"}}</p>
 *
 * @param sessionId           conversation id
 * @param exists              whether the engine has memory for it
 * @param memoryConfigured    whether the engine has conversation memory at all
 * @param messageCount        messages stored
 * @param lastActivityEpochMs last message time, epoch milliseconds; {@code null} if none
 * @param state               as the engine gives it; optional
 */
public record ConversationDTO(
        @NotBlank String sessionId,
        boolean exists,
        boolean memoryConfigured,
        @PositiveOrZero int messageCount,
        @PositiveOrZero Long lastActivityEpochMs,
        String state) {

    /** The answer for a session the engine does not know. */
    public static ConversationDTO unknown(String sessionId, boolean memoryConfigured) {
        return new ConversationDTO(sessionId, false, memoryConfigured, 0, null, null);
    }
}
