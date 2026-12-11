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
package com.merlab.stackflow.domain.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** {@link OperationDescriptor}: tokens without spaces and a sensible arity. */
class OperationDescriptorTest {

    private static OperationDescriptor operation(String token, int arity) {
        return new OperationDescriptor(token, token, "Filter", arity, null, null, OperationSource.MERLABCORE_RPN, false);
    }

    @Test
    void checksTokenAndArity() {
        assertEquals("+pwz", operation("+pwz", 2).token());
        assertThrows(IllegalArgumentException.class, () -> operation("low pass", 2));
        assertThrows(IllegalArgumentException.class, () -> operation("", 2));
        assertThrows(IllegalArgumentException.class, () -> operation("lpf", -1));
    }
}
