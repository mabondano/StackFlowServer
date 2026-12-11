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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One element of an RPN stack (DISENO_REVISION_3 §5, step E1.4): either a reference to stored data or the data itself,
 * never both. It knows nothing of MerLabCore; the adapter turns it into the objects of the library and back (E2.1).
 *
 * @param type  kind of the element
 * @param ref   reference to stored data, such as {@code signal:12}; {@code null} if {@code value} is set
 * @param value the data: a {@link Double} ({@code SCALAR}), a {@code List<Double>} ({@code VECTOR}, {@code SIGNAL}),
 *              a list of {@code [re, im]} pairs ({@code COMPLEX_VECTOR}), a {@link String} ({@code TEXT}, {@code IMAGE})
 *              or a map with the rows {@code inputs} and {@code targets} ({@code DATASET}); {@code null} if
 *              {@code ref} is set. Other numbers, such as the integers of JSON, become {@link Double}.
 * @param meta  extra information, such as {@code unit} or {@code sampleRate}; never {@code null}
 */
public record StackElement(ElementType type, String ref, Object value, Map<String, Object> meta) {

    public StackElement {
        Objects.requireNonNull(type, "type");
        if ((ref == null) == (value == null)) {
            throw new IllegalArgumentException("exactly one of ref and value must be set");
        }
        if (value != null) {
            value = StackValues.normalize(type, value);
        }
        meta = meta == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(meta));
    }

    /** A number. */
    public static StackElement scalar(double value) {
        return new StackElement(ElementType.SCALAR, null, value, null);
    }

    /** A list of numbers, such as weights. */
    public static StackElement vector(List<Double> values) {
        return new StackElement(ElementType.VECTOR, null, values, null);
    }

    /** The samples of a signal. */
    public static StackElement signal(List<Double> samples) {
        return new StackElement(ElementType.SIGNAL, null, samples, null);
    }

    /** A text. */
    public static StackElement text(String text) {
        return new StackElement(ElementType.TEXT, null, text, null);
    }

    /** The same element with one more piece of information. */
    public StackElement withMeta(String key, Object information) {
        Map<String, Object> more = new LinkedHashMap<>(meta);
        more.put(key, information);
        return new StackElement(type, ref, value, more);
    }

    /** How many numbers it holds; 1 for everything that is no list. Measures the memory a stack needs. */
    public int size() {
        if (value instanceof List<?> list) {
            return type == ElementType.COMPLEX_VECTOR ? 2 * list.size() : list.size();
        }
        if (value instanceof Map<?, ?> dataset) {
            return dataset.values().stream().mapToInt(rows -> ((List<?>) rows).stream()
                    .mapToInt(row -> ((List<?>) row).size()).sum()).sum();
        }
        return 1;
    }

    /** Stored data, such as {@code signal:12}. */
    public static StackElement ofRef(ElementType type, String ref) {
        return new StackElement(type, ref, null, null);
    }

    /** Whether the data still has to be loaded. */
    public boolean isReference() {
        return ref != null;
    }
}
