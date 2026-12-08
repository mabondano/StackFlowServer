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
package com.merlab.stackflow.adapter.jakarta.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CorrelationIdsTest {

    @ParameterizedTest
    @ValueSource(strings = {"7f3c2a90-1b4e-4c55-9d0e-2f6a8b1c3d4e", "flowscope.run_42", "A"})
    void acceptableClientIdIsKept(String fromClient) {
        assertEquals(fromClient, CorrelationIds.resolve(fromClient));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"abc\nFAKE LOG LINE", "with space", "semi;colon", "ü-umlaut"})
    void missingOrUnsafeIdIsReplacedByAUuid(String fromClient) {
        String id = CorrelationIds.resolve(fromClient);

        assertNotEquals(fromClient, id);
        assertEquals(id, UUID.fromString(id).toString(), "a new random UUID");
    }

    @Test
    void tooLongIdIsReplaced() {
        String sixtyFour = "a".repeat(64);

        assertEquals(sixtyFour, CorrelationIds.resolve(sixtyFour));
        assertNotEquals("a".repeat(65), CorrelationIds.resolve("a".repeat(65)));
    }

    @Test
    void everyNewIdIsDifferent() {
        assertNotEquals(CorrelationIds.resolve(null), CorrelationIds.resolve(null));
    }
}
