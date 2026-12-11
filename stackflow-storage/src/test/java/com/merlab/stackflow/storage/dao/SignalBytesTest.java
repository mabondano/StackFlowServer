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
package com.merlab.stackflow.storage.dao;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class SignalBytesTest {

    @Test
    void everyDigitComesBack() {
        List<Double> values = List.of(0.1, -1e-300, Math.PI, Double.MAX_VALUE, Double.NaN, Double.NEGATIVE_INFINITY, -0.0);
        assertEquals(values, SignalBytes.read(SignalBytes.write(values)));
        assertEquals(List.of(), SignalBytes.read(SignalBytes.write(List.of())));
        assertArrayEquals(new byte[] {0, 0, 0, 0, 0, 0, (byte) 0xF0, 0x3F}, SignalBytes.write(List.of(1.0)));
    }
}
