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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link UseCaseDTO}, {@link UseCaseListDTO} and {@link FlowListDTO}. */
class UseCaseDTOTest {

    private static final UseCaseDTO SUMMARY = new UseCaseDTO("document-summary", "Document summary",
            "Answers from one document", "DOCUMENT", "full-rag", List.of("document", "summary"),
            "What is this document about?");

    @Test
    void useCaseReadsTheReferenceShape() {
        String json = "{\"id\":\"document-summary\",\"title\":\"Document summary\",\"description\":\"Answers from one "
                + "document\",\"type\":\"DOCUMENT\",\"defaultFlow\":\"full-rag\",\"tags\":[\"document\",\"summary\"],"
                + "\"exampleQuestion\":\"What is this document about?\"}";
        assertEquals(SUMMARY, fromJson(json, UseCaseDTO.class));
        assertEquals(json, toJson(SUMMARY));
        assertValid(SUMMARY);
    }

    @Test
    void listIsWrappedLikeTheReference() {
        UseCaseDTO minimal = new UseCaseDTO("music-rag", "Music", null, null, null, List.of(), null);
        UseCaseListDTO list = new UseCaseListDTO(List.of(SUMMARY, minimal));
        assertEquals(list, roundTrip(list, UseCaseListDTO.class));
        assertTrue(toJson(list).startsWith("{\"useCases\":[{\"id\":\"document-summary\""));
        assertTrue(toJson(list).endsWith("{\"id\":\"music-rag\",\"title\":\"Music\",\"tags\":[]}]}"));
        assertValid(list);
        assertEquals(minimal, list.find("music-rag"));
        assertNull(list.find("unknown"));
        assertNull(list.find(null));
    }

    @Test
    void useCaseFieldsAreChecked() {
        assertEquals(Set.of("id", "title", "tags"), violatedFields(new UseCaseDTO("", " ", null, null, null, null, null)));
        assertEquals(Set.of("useCases[0].id", "useCases[0].tags[0].<list element>"), violatedFields(new UseCaseListDTO(
                List.of(new UseCaseDTO("x".repeat(101), "t", null, null, null, List.of(""), null)))));
        assertEquals(Set.of("useCases"), violatedFields(new UseCaseListDTO(null)));
    }

    @Test
    void flowListRoundTripsAndFinds() {
        FlowListDTO flows = fromJson("{\"flows\":[\"diagnostic-smoke\",\"full-rag\",\"simple-qa\"]}", FlowListDTO.class);
        assertEquals(new FlowListDTO(List.of("diagnostic-smoke", "full-rag", "simple-qa")), flows);
        assertEquals("{\"flows\":[\"diagnostic-smoke\",\"full-rag\",\"simple-qa\"]}", toJson(flows));
        assertValid(flows);
        assertTrue(flows.contains("full-rag"));
        assertFalse(flows.contains("graph"));
        assertFalse(flows.contains(null));
        assertValid(new FlowListDTO(List.of()));
        assertEquals(Set.of("flows"), violatedFields(new FlowListDTO(null)));
        assertEquals(Set.of("flows[1].<list element>"), violatedFields(new FlowListDTO(List.of("a", " "))));
    }
}
