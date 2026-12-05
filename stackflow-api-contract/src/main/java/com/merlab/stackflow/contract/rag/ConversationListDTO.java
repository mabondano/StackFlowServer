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
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

/**
 * Response of {@code GET /rag/conversations}: the conversations the engine's memory holds (reference shape
 * {@code ConversationListResponse}).
 *
 * <p>Listing needs a memory that can be scanned (Redis). With in-memory storage the endpoint answers
 * {@code 409 CAPABILITY_NOT_SUPPORTED} instead of this.</p>
 *
 * <p>Example: {@code {"memoryConfigured":true,"total":1,"items":[{"sessionId":"s1","exists":true,
 * "memoryConfigured":true,"messageCount":6}]}}</p>
 *
 * @param memoryConfigured whether the engine has conversation memory
 * @param total            number of conversations
 * @param items            their summaries
 */
public record ConversationListDTO(
        boolean memoryConfigured,
        @PositiveOrZero int total,
        @NotNull List<@NotNull @Valid ConversationDTO> items) {
}
