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

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of the conversation DTOs. */
class ConversationDTOTest {

    private static final ConversationDTO ACTIVE = new ConversationDTO("s-2026-12-05-01", true, true, 6,
            1_796_472_000_000L, "ACTIVE");

    @Test
    void conversationReadsTheReferenceShape() {
        String json = "{\"sessionId\":\"s-2026-12-05-01\",\"exists\":true,\"memoryConfigured\":true,\"messageCount\":6,"
                + "\"lastActivityEpochMs\":1796472000000,\"state\":\"ACTIVE\"}";
        assertEquals(ACTIVE, fromJson(json, ConversationDTO.class));
        assertEquals(json, toJson(ACTIVE));
        assertValid(ACTIVE);
    }

    @Test
    void unknownOrDeletedSession() {
        ConversationDTO unknown = ConversationDTO.unknown("s9", true);
        assertEquals("{\"sessionId\":\"s9\",\"exists\":false,\"memoryConfigured\":true,\"messageCount\":0}",
                toJson(unknown));
        assertEquals(unknown, roundTrip(unknown, ConversationDTO.class));
        assertValid(unknown);
        assertValid(ConversationDTO.unknown("s9", false));
        assertEquals(Set.of("sessionId", "messageCount", "lastActivityEpochMs"),
                violatedFields(new ConversationDTO("", true, true, -1, -1L, null)));
    }

    @Test
    void listRoundTrips() {
        ConversationListDTO list = new ConversationListDTO(true, 2, List.of(ACTIVE, ConversationDTO.unknown("s9", true)));
        assertEquals(list, roundTrip(list, ConversationListDTO.class));
        assertValid(list);
        assertTrue(toJson(list).startsWith("{\"memoryConfigured\":true,\"total\":2,\"items\":[{\"sessionId\""));
        assertEquals(Set.of("total", "items[0].sessionId"),
                violatedFields(new ConversationListDTO(true, -1, List.of(ConversationDTO.unknown(" ", true)))));
        assertEquals(Set.of("items"), violatedFields(new ConversationListDTO(false, 0, null)));
    }

    @Test
    void messagesReadTheReferenceShape() {
        ConversationMessagesDTO messages = new ConversationMessagesDTO("s1", 2, List.of(
                new ConversationMessageDTO(0, "user", "Hi", null), new ConversationMessageDTO(1, "assistant", "Hello", null)));
        String json = "{\"sessionId\":\"s1\",\"total\":2,\"messages\":[{\"index\":0,\"role\":\"user\",\"content\":\"Hi\"},"
                + "{\"index\":1,\"role\":\"assistant\",\"content\":\"Hello\"}]}";
        assertEquals(messages, fromJson(json, ConversationMessagesDTO.class));
        assertEquals(json, toJson(messages));
        assertValid(messages);
        assertFalse(messages.truncated());
        ConversationMessageDTO timed = new ConversationMessageDTO(4, "user", "What does chapter 3 say about tempo?",
                1_796_472_000_000L);
        assertEquals(timed, roundTrip(timed, ConversationMessageDTO.class));
    }

    @Test
    void messagesAreLimitedAndChecked() {
        ConversationMessagesDTO lastOne = new ConversationMessagesDTO("s1", 120,
                List.of(new ConversationMessageDTO(119, "assistant", "", null)));
        assertValid(lastOne);
        assertTrue(lastOne.truncated());
        assertValid(new ConversationMessagesDTO("s9", 0, List.of()));
        assertEquals(Set.of("sessionId", "total", "messages[0].index", "messages[0].role", "messages[0].content",
                "messages[0].createdAtEpochMs"), violatedFields(new ConversationMessagesDTO("", -1,
                        List.of(new ConversationMessageDTO(-1, " ", null, -5L)))));
        assertTrue(ConversationMessagesDTO.DEFAULT_LIMIT <= ConversationMessagesDTO.MAX_LIMIT);
    }
}
