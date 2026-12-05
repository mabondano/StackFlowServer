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
import jakarta.validation.constraints.PositiveOrZero;

/**
 * One message of a conversation, an item of {@link ConversationMessagesDTO#messages()} (reference shape
 * {@code ConversationMessageResponse}).
 *
 * <p>{@code role} comes from the engine's memory (e.g. {@code user}, {@code assistant}) and is not fixed here.</p>
 *
 * <p>Example: {@code {"index":0,"role":"user","content":"What does chapter 3 say about tempo?",
 * "createdAtEpochMs":1796472000000}}</p>
 *
 * @param index            position in the conversation, from 0
 * @param role             who wrote it
 * @param content          the text
 * @param createdAtEpochMs when, epoch milliseconds; optional
 */
public record ConversationMessageDTO(
        @PositiveOrZero int index,
        @NotBlank String role,
        @NotNull String content,
        @PositiveOrZero Long createdAtEpochMs) {
}
