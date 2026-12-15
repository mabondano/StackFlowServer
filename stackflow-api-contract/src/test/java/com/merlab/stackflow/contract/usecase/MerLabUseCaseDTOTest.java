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
package com.merlab.stackflow.contract.usecase;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link MerLabUseCaseDTO}, its references, its operations and its steps (DISENO_GSM §7). */
class MerLabUseCaseDTOTest {

    private static final UseCaseReferenceDTO PROJECT = UseCaseReferenceDTO.of("PROJECT", 4, "indicators");

    @Test
    void readsTheDocumentedJson() {
        MerLabUseCaseDTO useCase = new MerLabUseCaseDTO(2L, "EURUSD analysis", null,
                List.of(new UseCaseReferenceDTO("PROJECT", 4L, "indicators", true),
                        new UseCaseReferenceDTO("SCENARIO", 6L, "calm market", true)),
                List.of(new UseCaseOperationDTO("Compare results", Map.of("tolerance", 0.001))), Map.of("k", 3),
                List.of(new UseCaseStepDTO("calm", "SCENARIO", 6L, null, null, null, null),
                        new UseCaseStepDTO("sum", "RPN", null, null, List.of("calm"), "sum", null)),
                "sum", "READY", List.of(), 1L,
                "2026-12-15T12:00:00Z", "2026-12-15T12:00:00Z");
        String json = "{\"id\":2,\"name\":\"EURUSD analysis\",\"references\":[{\"type\":\"PROJECT\",\"id\":4,"
                + "\"role\":\"indicators\",\"available\":true},{\"type\":\"SCENARIO\",\"id\":6,"
                + "\"role\":\"calm market\",\"available\":true}],\"operations\":[{\"name\":\"Compare results\","
                + "\"params\":{\"tolerance\":0.001}}],\"config\":{\"k\":3},\"steps\":[{\"name\":\"calm\","
                + "\"kind\":\"SCENARIO\",\"id\":6},{\"name\":\"sum\",\"kind\":\"RPN\",\"input\":[\"calm\"],"
                + "\"operation\":\"sum\"}],\"output\":\"sum\",\"status\":\"READY\",\"missing\":[],"
                + "\"createdBy\":1,\"createdAt\":\"2026-12-15T12:00:00Z\","
                + "\"updatedAt\":\"2026-12-15T12:00:00Z\"}";
        assertEquals(useCase, fromJson(json, MerLabUseCaseDTO.class));
        assertEquals(json, toJson(useCase));
        assertValid(useCase);
    }

    @Test
    void itMayStartEmpty() {
        assertValid(fromJson("{\"name\":\"New\"}", MerLabUseCaseDTO.class));
    }

    @Test
    void fieldsAreChecked() {
        assertEquals(Set.of("name", "references[0].type", "references[0].id", "operations[0].name"),
                violatedFields(MerLabUseCaseDTO.request("", null,
                        List.of(new UseCaseReferenceDTO("AGENT", null, null, null)),
                        List.of(new UseCaseOperationDTO(" ", null)))));
        assertEquals(Set.of("steps[0].name", "steps[0].kind", "steps[0].id", "steps[0].pipelineVersion",
                "steps[0].operation"), violatedFields(fromJson("{\"name\":\"u\",\"steps\":[{\"kind\":\"LOAD\",\"id\":0,"
                + "\"pipelineVersion\":0,\"operation\":\"\"}]}", MerLabUseCaseDTO.class)));
        assertEquals(Set.of("references"), violatedFields(MerLabUseCaseDTO.request("u", null,
                Collections.nCopies(MerLabUseCaseDTO.MAX_PARTS + 1, PROJECT), null)));
    }
}
