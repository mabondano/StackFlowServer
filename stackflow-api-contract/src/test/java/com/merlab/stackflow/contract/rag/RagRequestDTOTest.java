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

import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link RagRequestDTO}. */
class RagRequestDTOTest {

    @Test
    void readsTheDocumentedJson() {
        String json = "{\"useCaseId\":\"uc-a0\",\"sessionId\":\"s-2026-12-05-01\","
                + "\"userInput\":\"What does chapter 3 say about tempo?\",\"orchestrationMode\":\"FULL_RAG\"}";
        RagRequestDTO request = fromJson(json, RagRequestDTO.class);
        assertEquals(new RagRequestDTO("uc-a0", "s-2026-12-05-01", "What does chapter 3 say about tempo?", "FULL_RAG"),
                request);
        assertEquals(json, toJson(request));
        assertValid(request);
    }

    @Test
    void modeIsOptionalAndOnlyItsShapeIsChecked() {
        RagRequestDTO defaultFlow = RagRequestDTO.of("uc-a0", "s1", "hello");
        assertEquals("{\"useCaseId\":\"uc-a0\",\"sessionId\":\"s1\",\"userInput\":\"hello\"}", toJson(defaultFlow));
        assertEquals(defaultFlow, roundTrip(defaultFlow, RagRequestDTO.class));
        assertValid(defaultFlow);
        // Pegasus modes and possible aliases (decision O1, J3.1) all have a valid shape.
        for (String mode : new String[] {"LLM_DIRECT", "SIMPLE_RAG", "FULL_RAG", "DIAGNOSTIC_SMOKE", "SIMPLE", "GRAPH"}) {
            assertValid(new RagRequestDTO("uc-a0", "s1", "q", mode));
        }
        for (String mode : new String[] {"", "full_rag", "FULL-RAG", "FULL RAG", "_X", "1MODE", "M".repeat(51)}) {
            assertEquals(Set.of("orchestrationMode"), violatedFields(new RagRequestDTO("uc-a0", "s1", "q", mode)), mode);
        }
    }

    @Test
    void requiredFieldsAndLimits() {
        assertEquals(Set.of("useCaseId", "sessionId", "userInput"), violatedFields(new RagRequestDTO(null, " ", "", null)));
        assertEquals(Set.of("useCaseId", "sessionId", "userInput"), violatedFields(RagRequestDTO.of("u".repeat(101),
                "s".repeat(101), "q".repeat(RagRequestDTO.MAX_INPUT_LENGTH + 1))));
        assertValid(RagRequestDTO.of("u", "s", "q".repeat(RagRequestDTO.MAX_INPUT_LENGTH)));
    }

    @Test
    void sessionIdHasNoSpaces() {
        assertEquals(Set.of("sessionId"), violatedFields(RagRequestDTO.of("uc", "my session", "q")));
        assertEquals(Set.of("sessionId"), violatedFields(RagRequestDTO.of("uc", "s1\n", "q")));
        assertValid(RagRequestDTO.of("uc", "8f14e45f-ceea-467a-9575-3c2d1f0b4a11", "q"));
    }
}
