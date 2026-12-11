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
package com.merlab.stackflow.contract.stack;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of the stack session DTOs: session state, push, apply and snapshot. */
class StackSessionDTOTest {

    private static final StackElementDTO SIGNAL = StackElementDTO.ofRef("SIGNAL", "signal:12");
    private static final StackElementDTO FILTERED = StackElementDTO.ofRef("SIGNAL", "signal:31");
    private static final String EXPIRES = "2026-12-05T12:30:00Z";

    @Test
    void sessionReadsTheDocumentedJsonShape() {
        String json = "{\"id\":\"s-7f3a\",\"depth\":2,\"maxDepth\":256,\"top\":{\"type\":\"SIGNAL\",\"ref\":\"signal:31\"},"
                + "\"expiresAt\":\"2026-12-05T12:30:00Z\"}";
        StackSessionDTO session = new StackSessionDTO("s-7f3a", 2, 256, FILTERED, EXPIRES);
        assertEquals(session, fromJson(json, StackSessionDTO.class));
        assertEquals(json, toJson(session));
        assertValid(session);
    }

    @Test
    void emptySessionHasNoTop() {
        StackSessionDTO empty = new StackSessionDTO("s-1", 0, 256, null, EXPIRES);
        assertEquals("{\"id\":\"s-1\",\"depth\":0,\"maxDepth\":256,\"expiresAt\":\"" + EXPIRES + "\"}", toJson(empty));
        assertEquals(empty, roundTrip(empty, StackSessionDTO.class));
        assertValid(empty);
    }

    @Test
    void sessionFieldsAreChecked() {
        assertEquals(Set.of("id", "depth", "maxDepth", "expiresAt"),
                violatedFields(new StackSessionDTO("", -1, 0, null, null)));
        assertEquals(Set.of("top.value"),
                violatedFields(new StackSessionDTO("s", 1, 8, new StackElementDTO("SCALAR", null, null, null), EXPIRES)));
    }

    @Test
    void pushTakesOneToSixtyFourValidElements() {
        StackPushDTO push = new StackPushDTO(List.of(SIGNAL, StackElementDTO.ofValue("SCALAR", 8000)));
        assertEquals(push, roundTrip(push, StackPushDTO.class));
        assertValid(push);
        assertEquals(Set.of("elements"), violatedFields(new StackPushDTO(List.of())));
        assertEquals(Set.of("elements"), violatedFields(new StackPushDTO(null)));
        assertEquals(Set.of("elements"), violatedFields(new StackPushDTO(Collections.nCopies(65, SIGNAL))));
        assertEquals(Set.of("elements[0].ref"),
                violatedFields(new StackPushDTO(List.of(StackElementDTO.ofRef("SIGNAL", "dataset:x")))));
    }

    @Test
    void applyReadsTheDocumentedJsonShapeAndChecksTheToken() {
        StackApplyDTO apply = new StackApplyDTO("lpf", Map.of("order", 4));
        assertEquals(apply, fromJson("{\"token\":\"lpf\",\"params\":{\"order\":4}}", StackApplyDTO.class));
        assertValid(apply);
        assertValid(new StackApplyDTO("+", null));
        assertEquals(Set.of("token"), violatedFields(new StackApplyDTO("low pass", null)));
        assertEquals(Set.of("token"), violatedFields(new StackApplyDTO(null, null)));
    }

    @Test
    void snapshotRoundTripsInOrder() {
        StackSnapshotDTO snapshot = new StackSnapshotDTO("s-7f3a", List.of(SIGNAL, FILTERED), "2026-12-05T12:05:00Z");
        assertEquals(snapshot, roundTrip(snapshot, StackSnapshotDTO.class));
        assertValid(snapshot);
        assertValid(new StackSnapshotDTO("s-1", List.of(), "2026-12-05T12:05:00Z"));
        assertEquals(Set.of("sessionId", "elements", "takenAt"), violatedFields(new StackSnapshotDTO(" ", null, "")));
    }
}
