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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Brings the value of a {@link StackElement} into its one form (E2.1), however it was written in JSON: every number is
 * a {@link Double}, every list cannot be changed. A value that does not fit the type is refused.
 */
final class StackValues {

    private StackValues() {
    }

    /** @throws IllegalArgumentException if the value does not fit the type; the message says what is expected */
    static Object normalize(ElementType type, Object value) {
        return switch (type) {
            case SCALAR -> number(value, "a number");
            case VECTOR, SIGNAL -> numbers(value);
            case COMPLEX_VECTOR -> complex(value);
            case TEXT, IMAGE -> text(value);
            case DATASET -> dataset(value);
            case MODEL_REF -> throw new IllegalArgumentException("a model is always given by reference");
        };
    }

    private static Double number(Object value, String expected) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        // JSON has no such numbers; Jackson writes them as text, so what the server gives it also takes
        if ("NaN".equals(value) || "Infinity".equals(value) || "-Infinity".equals(value)) {
            return Double.valueOf((String) value);
        }
        throw new IllegalArgumentException("expected " + expected);
    }

    private static List<Double> numbers(Object value) {
        if (!(value instanceof Collection<?> list)) {
            throw new IllegalArgumentException("expected a list of numbers");
        }
        List<Double> numbers = new ArrayList<>(list.size());
        for (Object one : list) {
            numbers.add(number(one, "a list of numbers"));
        }
        return Collections.unmodifiableList(numbers);
    }

    private static List<List<Double>> complex(Object value) {
        List<List<Double>> pairs = table(value, "a list of [re, im] pairs");
        if (pairs.stream().anyMatch(pair -> pair.size() != 2)) {
            throw new IllegalArgumentException("expected a list of [re, im] pairs");
        }
        return pairs;
    }

    private static List<List<Double>> table(Object value, String expected) {
        if (!(value instanceof Collection<?> rows) || rows.stream().anyMatch(row -> !(row instanceof Collection<?>))) {
            throw new IllegalArgumentException("expected " + expected);
        }
        return rows.stream().map(StackValues::numbers).toList();
    }

    private static Map<String, List<List<Double>>> dataset(Object value) {
        String expected = "{\"inputs\":[[…]],\"targets\":[[…]]}";
        if (!(value instanceof Map<?, ?> map) || map.size() != 2 || !map.containsKey("inputs")
                || !map.containsKey("targets")) {
            throw new IllegalArgumentException("expected " + expected);
        }
        List<List<Double>> inputs = table(map.get("inputs"), expected);
        List<List<Double>> targets = table(map.get("targets"), expected);
        if (inputs.isEmpty() || inputs.size() != targets.size()) {
            throw new IllegalArgumentException("inputs and targets need the same number of rows, at least one");
        }
        return Map.of("inputs", inputs, "targets", targets);
    }

    private static String text(Object value) {
        if (value instanceof String text) {
            return text;
        }
        throw new IllegalArgumentException("expected a text");
    }
}
