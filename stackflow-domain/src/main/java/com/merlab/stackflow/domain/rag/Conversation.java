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
package com.merlab.stackflow.domain.rag;

import java.util.List;
import java.util.Objects;

/**
 * What the engine remembers of one conversation.
 *
 * @param sessionId            id chosen by the client
 * @param state                whether there is something
 * @param messageCount         number of messages
 * @param lastActivityEpochMs  time of the last message; {@code null} if there is none
 */
public record Conversation(String sessionId, State state, int messageCount, Long lastActivityEpochMs) {

    /** Whether the engine knows a conversation. */
    public enum State {
        /** It has messages. */
        FOUND,
        /** The engine has a memory, but nothing for this id. */
        EMPTY,
        /** The engine keeps no conversations. */
        MEMORY_NOT_CONFIGURED
    }

    /**
     * One message.
     *
     * @param index            position, from 0
     * @param role             who wrote it, as the engine names it
     * @param content          the text
     * @param createdAtEpochMs when; may be {@code null}
     */
    public record Message(int index, String role, String content, Long createdAtEpochMs) {

        public Message {
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(content, "content");
        }
    }

    /**
     * The last messages of a conversation.
     *
     * @param total    messages in the conversation
     * @param messages the last ones, oldest first
     */
    public record Messages(int total, List<Message> messages) {

        public Messages {
            messages = messages == null ? List.of() : List.copyOf(messages);
        }
    }

    public Conversation {
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(state, "state");
        if (state != State.FOUND && messageCount != 0) {
            throw new IllegalArgumentException("A conversation that is not there has no messages");
        }
    }

    /** A conversation without messages. */
    public static Conversation none(String sessionId, State state) {
        return new Conversation(sessionId, state, 0, null);
    }
}
