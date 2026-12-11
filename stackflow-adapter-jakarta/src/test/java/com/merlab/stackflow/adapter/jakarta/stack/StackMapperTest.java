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
package com.merlab.stackflow.adapter.jakarta.stack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.contract.stack.StackApplyDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import com.merlab.stackflow.contract.stack.StackSessionDTO;
import com.merlab.stackflow.contract.stack.StackSnapshotDTO;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.rpn.StackState;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StackMapperTest {

    private static final Instant NOW = Instant.parse("2026-12-11T18:00:00Z");

    private static ErrorDetail detail(org.junit.jupiter.api.function.Executable call) {
        return assertThrows(ValidationFailedException.class, call).details().get(0);
    }

    @Test
    void elementsOfARequest() {
        assertEquals(List.of(), StackMapper.toElements("inputs", null));
        assertEquals(Map.of(), StackMapper.toVariables(null));
        assertEquals(List.of(StackElement.scalar(3), StackElement.ofRef(ElementType.SIGNAL, "signal:12")),
                StackMapper.toElements("inputs",
                        List.of(StackElementDTO.ofValue("SCALAR", 3), StackElementDTO.ofRef("SIGNAL", "signal:12"))));
        assertEquals(Map.of("a", StackElement.signal(List.of(1.0, 2.0)).withMeta("unit", "V")),
                StackMapper.toVariables(Map.of("a", new StackElementDTO("SIGNAL", null, List.of(1, 2), Map.of("unit", "V")))));
    }

    @Test
    void aWrongValueIsNamed() {
        assertEquals(new ErrorDetail("inputs[1].value", "SIGNAL: expected a list of numbers"),
                detail(() -> StackMapper.toElements("inputs",
                        List.of(StackElementDTO.ofValue("SCALAR", 3), StackElementDTO.ofValue("SIGNAL", "abc")))));
        assertEquals("variables.a.value",
                detail(() -> StackMapper.toVariables(Map.of("a", StackElementDTO.ofValue("SCALAR", "abc")))).field());
    }

    @Test
    void optionsAreNotIgnoredSilently() {
        assertEquals("movavg", StackMapper.toToken(new StackApplyDTO("movavg", Map.of())));
        assertEquals("params", detail(() -> StackMapper.toToken(new StackApplyDTO("movavg", Map.of("window", 3)))).field());
    }

    @Test
    void answers() {
        StackElement plot = StackElement.signal(List.of(1.0)).withMeta("title", "Raw");
        StackElementDTO dto = new StackElementDTO("SIGNAL", null, List.of(1.0), Map.of("title", "Raw"));
        StackElementDTO one = StackElementDTO.ofValue("SCALAR", 1.0);
        assertNull(StackMapper.toDTO(new RpnResult(List.of(plot), List.of())).plots());
        assertEquals(List.of(dto), StackMapper.toDTO(new RpnResult(List.of(), List.of(plot))).plots());

        assertEquals(new StackSessionDTO("s", 0, 8, null, "2026-12-11T18:00:00Z"),
                StackMapper.toDTO(new StackState("s", 8, List.of(), NOW)));
        StackState two = new StackState("s", 8, List.of(plot, StackElement.scalar(1)), NOW);
        assertEquals(new StackSessionDTO("s", 2, 8, one, "2026-12-11T18:00:00Z"), StackMapper.toDTO(two));
        assertEquals(new StackSnapshotDTO("s", List.of(dto, one), "2026-12-11T18:00:00Z"), StackMapper.toSnapshotDTO(two, NOW));
    }
}
