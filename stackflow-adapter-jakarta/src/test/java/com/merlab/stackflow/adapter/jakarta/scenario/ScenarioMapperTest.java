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
package com.merlab.stackflow.adapter.jakarta.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.contract.scenario.ScenarioDTO;
import com.merlab.stackflow.contract.scenario.ScenarioEntityDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.scenario.SavedScenario;
import com.merlab.stackflow.scenario.ScenarioContent;
import com.merlab.stackflow.scenario.ScenarioManager;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link ScenarioMapper} (GSM5.4). */
class ScenarioMapperTest {

    @Test
    void aRequestWithOnlyAName() {
        assertEquals(new ScenarioContent("x", null, null, null, List.of(), Map.of(), List.of()),
                ScenarioMapper.toContent(ScenarioDTO.request("x", null, null, null, null)));
    }

    @Test
    void everyFieldArrives() {
        ScenarioDTO body = new ScenarioDTO(9L, "x", "text", 4L, 3, List.of(ScenarioEntityDTO.of("signal:12", "input")),
                Map.of("cutoff", 0.2), List.of(new StackElementDTO("SCALAR", null, 7, null)), "READY", null, null, null,
                null, null, null);
        assertEquals(new ScenarioContent("x", "text", 4L, 3, List.of(new ScenarioContent.Data("signal:12", "input")),
                Map.of("cutoff", 0.2), List.of(StackElement.scalar(7))), ScenarioMapper.toContent(body));
    }

    @Test
    void aModelIsNoDataYet() {
        ScenarioDTO body = ScenarioDTO.request("x", null, null, List.of(ScenarioEntityDTO.of("model:5", null)), null);
        ValidationFailedException e = assertThrows(ValidationFailedException.class, () -> ScenarioMapper.toContent(body));
        assertEquals("data[0].ref", e.details().get(0).field());
    }

    @Test
    void theAnswer() {
        Instant noon = Instant.parse("2026-12-15T12:00:00Z");
        ScenarioDTO ready = ScenarioMapper.toDTO(new SavedScenario(5, "x", null, 4L, 3,
                List.of(new SavedScenario.Data(21, "signal:12", "input", true)), Map.of(), List.of(), List.of(), 17L, 1L,
                noon, noon));
        assertEquals("READY", ready.status());
        assertEquals(true, ready.golden());
        assertEquals(new ScenarioEntityDTO(21L, "signal:12", "input", true), ready.data().get(0));
        assertNull(ready.stackSnapshot());
        assertEquals("2026-12-15T12:00:00Z", ready.createdAt());
        ScenarioDTO draft = ScenarioMapper.toDTO(new SavedScenario(5, "x", null, null, null, List.of(), Map.of(),
                List.of(StackElement.scalar(7)), List.of("projectId"), null, null, noon, noon));
        assertEquals("DRAFT", draft.status());
        assertEquals(false, draft.golden());
        assertEquals(1, draft.stackSnapshot().size());
    }

    @Test
    void bothSidesHaveTheSameLimit() {
        assertEquals(ScenarioDTO.MAX_DATA, ScenarioManager.MAX_DATA);
    }
}
