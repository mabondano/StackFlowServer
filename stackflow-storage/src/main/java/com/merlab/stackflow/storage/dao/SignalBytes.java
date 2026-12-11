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

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.util.ArrayList;
import java.util.List;

/** The values of a signal as bytes (E5.15), with all their digits. Pure Java. */
public final class SignalBytes {

    /** Name of this format in {@code signal_data.format}. */
    public static final String FORMAT = "DOUBLE_LE";

    private SignalBytes() {
    }

    public static byte[] write(List<Double> values) {
        ByteBuffer bytes = ByteBuffer.allocate(values.size() * Double.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        values.forEach(bytes::putDouble);
        return bytes.array();
    }

    public static List<Double> read(byte[] bytes) {
        DoubleBuffer numbers = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asDoubleBuffer();
        List<Double> values = new ArrayList<>(numbers.remaining());
        while (numbers.hasRemaining()) {
            values.add(numbers.get());
        }
        return values;
    }
}
