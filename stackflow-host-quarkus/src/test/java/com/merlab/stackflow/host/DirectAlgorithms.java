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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.signals.core.Complex;
import com.merlab.signals.core.Signal;
import com.merlab.signals.core.SignalGenerator;
import com.merlab.signals.core.SignalProcessor;
import com.merlab.stackflow.contract.ml.AlgorithmExamples;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The examples of the algorithms from E6 on, calculated with MerLabCore directly and nothing of StackFlow: the numbers must
 * be the same as by REST, with all their digits.
 */
final class DirectAlgorithms {

    /** Classes whose examples use every method. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.core.SignalGenerator"
            // next classes
    );

    /** They read a file ({@code AlgorithmDataTest}), or give other random numbers each time. */
    static final Set<String> WITHOUT_EXAMPLE = Set.of("loadSignalFromFile [filePath]", "loadSignalFromFile2 [filePath]",
            "generateWhiteNoise [amplitude, size]");

    private static final ObjectMapper JSON = new ObjectMapper();

    /** Name of the example → what each action gives back. */
    private static final Map<String, Supplier<List<Object>>> CALLS = new LinkedHashMap<>();

    static {
        String generator = "com.merlab.signals.core.SignalGenerator";
        CALLS.put(generator, () -> results(new SignalGenerator(SignalGenerator.Type.SINEALL, 16, 2, 2, 0, false, 0, 0, "")
                .getSignal()));
        CALLS.put(generator + " shapes", () -> results(SignalGenerator.generateSine(8, 1, 1),
                SignalGenerator.generateSineWave(8, 1, 0), SignalGenerator.generateSineWave(8, 1, 1.5),
                SignalGenerator.generateSineAll(8, 1, 1, 0, true), SignalGenerator.generateSquare(8, 1, 1),
                SignalGenerator.generateTriangle(8, 1, 1), SignalGenerator.generateSawtooth(8, 3.5),
                SignalGenerator.generateDelta(8, 2), SignalGenerator.generateDC(8, 4.2)));
        CALLS.put(generator + " noise", () -> results(SignalGenerator.generateWhiteNoise(10, 0.5, 42)));
        // next calls
    }

    private DirectAlgorithms() {
    }

    private static List<Object> results(Object... results) {
        return Arrays.asList(results);
    }

    /** Only the examples of the families; the first twelve have their own tests. */
    static void compare(AlgorithmExamples.Example example, String answer) {
        Supplier<List<Object>> call = CALLS.get(example.name());
        if (call == null) {
            assertEquals(false, COMPLETE.contains(example.id()) && example.name().contains(" "), example.name());
            return;
        }
        List<Object> actual = new ArrayList<>();
        try {
            JSON.readTree(answer).get("results").forEach(result -> actual.add(plain(result.get("value"))));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(answer, e);
        }
        assertEquals(call.get().stream().map(DirectAlgorithms::plain).toList(), actual, example.name());
    }

    /** Numbers as double, and lists of them. */
    private static Object plain(Object value) {
        if (value instanceof Signal signal) {
            return List.copyOf(signal.getValues());
        }
        if (value instanceof Complex number) {
            return List.of(number.re, number.im);
        }
        if (value instanceof SignalProcessor.Complex2 number) {
            return List.of(number.re, number.im);
        }
        if (value instanceof JsonNode node) {
            return plain(JSON.convertValue(node, Object.class));
        }
        if (value instanceof Object[] array) {
            return plain(Arrays.asList(array));
        }
        if (value instanceof double[] array) {
            return Arrays.stream(array).boxed().toList();
        }
        if (value instanceof List<?> list) {
            return list.stream().map(DirectAlgorithms::plain).toList();
        }
        return value instanceof Number number ? (Object) number.doubleValue() : value;
    }
}
