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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The rules of the values of PegasusRAG (J1.1). */
class RagDomainTest {

    private static RagResult result(RagOutcome outcome, boolean valid) {
        return new RagResult(outcome, valid, "document-summary", "text", "TEXT", null, null, null, null);
    }

    @Test
    void onlyACompletedRunHasAValidAnswer() {
        assertEquals(RagOutcome.COMPLETED, result(RagOutcome.COMPLETED, true).outcome());
        assertEquals(List.of(), result(RagOutcome.ABORTED, false).sources());
        assertThrows(IllegalArgumentException.class, () -> result(RagOutcome.ABORTED, true));
    }

    @Test
    void aConversationThatIsNotThereHasNoMessages() {
        assertEquals(0, Conversation.none("s1", Conversation.State.EMPTY).messageCount());
        assertThrows(IllegalArgumentException.class,
                () -> new Conversation("s1", Conversation.State.MEMORY_NOT_CONFIGURED, 2, null));
    }

    @Test
    void missingListsAreEmpty() {
        assertEquals(List.of(), new RunLog("run", null, null, "OK", null, 0, null).entries());
        assertEquals(List.of(), new RagUseCase("id", "Title", null, null, null, null, null).tags());
        assertEquals(List.of(), new RagTrace("t", "flow", null, null).events());
    }
}
