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
package com.merlab.stackflow.adapter.merlabcore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.signals.core.Complex;
import com.merlab.signals.core.Signal;
import com.merlab.signals.data.DataSet;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** {@link StackElementCodec}: there and back without losing anything, one case per type. */
class StackElementCodecTest {

    private static StackElement element(ElementType type, Object value) {
        return new StackElement(type, null, value, Map.of("unit", "V"));
    }

    static Stream<Arguments> everyType() {
        return Stream.of(
                Arguments.of(element(ElementType.SCALAR, 0.1), Double.class),
                Arguments.of(element(ElementType.SIGNAL, List.of(1.0, -2.5, Double.MAX_VALUE)), Signal.class),
                Arguments.of(element(ElementType.VECTOR, List.of(0.25, 0.75)), Signal.class),
                Arguments.of(element(ElementType.COMPLEX_VECTOR, List.of(List.of(1.0, 0.0), List.of(0.0, -1.0))), List.class),
                Arguments.of(element(ElementType.TEXT, "Señal"), String.class),
                Arguments.of(element(ElementType.DATASET, Map.of("inputs", List.of(List.of(0.0, 1.0)), "targets",
                        List.of(List.of(1.0)))), DataSet.class));
    }

    @ParameterizedTest
    @MethodSource("everyType")
    void thereAndBack(StackElement element, Class<?> expected) {
        StackElementCodec codec = new StackElementCodec();
        Object object = codec.decode(element);
        assertInstanceOf(expected, object);
        assertSame(element, codec.encode(object), "untouched, with its meta");

        // a new object with the same content, as an operation gives it: only meta and the name VECTOR are gone
        StackElement fresh = new StackElementCodec().encode(object);
        assertEquals(element.value(), fresh.value());
        assertEquals(element.type() == ElementType.VECTOR ? ElementType.SIGNAL : element.type(), fresh.type());
    }

    @Test
    void theOtherResultsOfMerLabCore() {
        StackElementCodec codec = new StackElementCodec();
        assertEquals(StackElement.scalar(3), codec.encode(3));
        assertEquals(StackElement.vector(List.of(0.5, 0.5)), codec.encode(new double[] {0.5, 0.5}));
        assertEquals(StackElement.vector(List.of(0.5)), codec.encode(List.of(0.5)));
        assertEquals(StackElement.text("true"), codec.encode(true));
        assertEquals(List.of(List.of(1.0, 2.0)), codec.encode(List.of(new Complex(1, 2))).value());
        assertThrows(IllegalArgumentException.class, () -> codec.encode(new Object()));
    }

    @Test
    void aReferenceMustBeLoadedFirst() {
        StackElement ref = StackElement.ofRef(ElementType.SIGNAL, "signal:12");
        assertThrows(IllegalArgumentException.class, () -> new StackElementCodec().decode(ref));
    }
}
