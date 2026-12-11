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
package com.merlab.stackflow.domain.stack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link StackElement}: a reference or a value, and nothing that changes from outside. */
class StackElementTest {

    @Test
    void holdsAValueOrAReference() {
        assertEquals(8000.0, StackElement.scalar(8000).value());
        assertFalse(StackElement.text("title").isReference());
        assertTrue(StackElement.ofRef(ElementType.SIGNAL, "signal:12").isReference());
        assertThrows(IllegalArgumentException.class,
                () -> new StackElement(ElementType.SIGNAL, "signal:12", List.of(1.0), null));
        assertThrows(IllegalArgumentException.class, () -> new StackElement(ElementType.SIGNAL, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new StackElement(ElementType.MODEL_REF, null, "weights", null));
    }

    @Test
    void doesNotChangeFromOutside() {
        List<Double> samples = new ArrayList<>(List.of(1.0, 2.0));
        Map<String, Object> meta = new HashMap<>(Map.of("unit", "V"));
        StackElement signal = StackElement.signal(samples);
        StackElement withMeta = new StackElement(ElementType.SCALAR, null, 1.0, meta);
        samples.add(3.0);
        meta.put("unit", "A");
        assertEquals(List.of(1.0, 2.0), signal.value());
        assertEquals(Map.of("unit", "V"), withMeta.meta());
        assertEquals(Map.of(), signal.meta());
    }

    /** JSON brings integers and lists that can change: there is one form for all. */
    @Test
    void everyNumberBecomesADouble() {
        assertEquals(StackElement.scalar(8000), new StackElement(ElementType.SCALAR, null, 8000, null));
        assertEquals(List.of(1.0, 2.5), new StackElement(ElementType.SIGNAL, null, List.of(1, 2.5), null).value());
        assertEquals(Double.NaN, new StackElement(ElementType.SCALAR, null, "NaN", null).value());
        StackElement dataset = new StackElement(ElementType.DATASET, null,
                Map.of("inputs", List.of(List.of(0, 1), List.of(1, 1)), "targets", List.of(List.of(1), List.of(0))), null);
        assertEquals(Map.of("inputs", List.of(List.of(0.0, 1.0), List.of(1.0, 1.0)),
                "targets", List.of(List.of(1.0), List.of(0.0))), dataset.value());
        assertEquals(6, dataset.size());
    }

    @Test
    void refusesAValueThatDoesNotFitTheType() {
        Map<ElementType, Object> wrong = Map.of(
                ElementType.SCALAR, "8000",
                ElementType.SIGNAL, 5,
                ElementType.VECTOR, Arrays.asList(1.0, null),
                ElementType.COMPLEX_VECTOR, List.of(List.of(1.0)),
                ElementType.TEXT, 1,
                ElementType.DATASET, Map.of("inputs", List.of(List.of(1)), "targets", List.of()));
        wrong.forEach((type, value) ->
                assertThrows(IllegalArgumentException.class, () -> new StackElement(type, null, value, null), type.name()));
    }

    @Test
    void addsInformationToACopy() {
        StackElement signal = StackElement.signal(List.of(1.0, 2.0));
        assertEquals(Map.of("title", "Raw"), signal.withMeta("title", "Raw").meta());
        assertEquals(Map.of(), signal.meta());
        assertEquals(2, signal.size());
        assertEquals(1, StackElement.text("hello").size());
    }
}
