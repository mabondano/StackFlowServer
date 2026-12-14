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
package com.merlab.stackflow.adapter.merlabcore.algorithm;

import com.merlab.signals.core.Signal;
import com.merlab.signals.core.SignalStack;
import com.merlab.signals.ml.DeepEquilibriumProcessor;
import com.merlab.signals.ml.MixtureOfExpertsProcessor;
import com.merlab.signals.ml.PhysicsResidualProcessor;
import com.merlab.signals.reporter.ModelInfo;
import java.lang.reflect.Constructor;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

/** Says how to write a value in JSON, for {@code GET /ml/algorithms/{id}}. */
final class TypeText {

    private static final Map<Class<?>, String> PLAIN = Map.ofEntries(Map.entry(int.class, "integer"),
            Map.entry(Integer.class, "integer"), Map.entry(long.class, "integer"), Map.entry(Long.class, "integer"),
            Map.entry(double.class, "number"), Map.entry(Double.class, "number"), Map.entry(boolean.class, "boolean"),
            Map.entry(Boolean.class, "boolean"), Map.entry(String.class, "text"), Map.entry(Signal.class, "signal"),
            Map.entry(Object.class, "any value"), Map.entry(Random.class, "integer (seed)"),
            Map.entry(Path.class, "file name"), Map.entry(SignalStack.class, "list of signals, the last one on top"));

    private final Library library;
    private final ParameterNames names;

    TypeText(Library library, ParameterNames names) {
        this.library = library;
        this.names = names;
    }

    String of(Type type) {
        Class<?> raw = JsonToJava.raw(type);
        if (PLAIN.containsKey(raw)) {
            return PLAIN.get(raw);
        }
        if (raw.isArray()) {
            return listOf(type instanceof GenericArrayType array ? array.getGenericComponentType() : raw.getComponentType());
        }
        if (raw == List.class || raw == Set.class || raw == Collection.class) {
            return listOf(JsonToJava.argument(type, 0));
        }
        if (raw == Map.class) {
            return "object of " + plural(of(JsonToJava.argument(type, 1)));
        }
        if (raw == DoubleUnaryOperator.class) {
            return "one of " + String.join(", ", JsonToJava.functions());
        }
        if (raw == ToDoubleFunction.class && JsonToJava.argument(type, 0) == double[].class) {
            return Formula.NUMBER;
        }
        if (raw == UnaryOperator.class && JsonToJava.argument(type, 0) == double[].class
                || raw == MixtureOfExpertsProcessor.Expert.class) {
            return Formula.LIST;
        }
        if (raw == PhysicsResidualProcessor.Dynamics.class) {
            return "formula in RPN that gives a number, with x0 (the time) and x1 (the state)";
        }
        if (raw == PhysicsResidualProcessor.ParametricSolution.class) {
            return "formula in RPN that gives a number, with x0 (the time) and x1, x2, ... (the parameters)";
        }
        if (raw == DeepEquilibriumProcessor.EquilibriumFunction.class) {
            return "formula in RPN that gives a list, with x0, x1, ... (the state, then the input)";
        }
        if (raw == Function.class && JsonToJava.argument(type, 0) == Signal.class) {
            return Formula.LIST;
        }
        if (raw.isEnum()) {
            return "one of " + String.join(", ",
                    Arrays.stream(raw.getEnumConstants()).map(one -> ((Enum<?>) one).name()).toList());
        }
        return object(raw);
    }

    private List<String> given(Constructor<?> constructor) {
        List<String> all = names.of(constructor);
        return IntStream.range(0, all.size()).filter(i -> !JsonToJava.ownedByServer(constructor, all, i)).mapToObj(all::get)
                .toList();
    }

    private String listOf(Type item) {
        return "list of " + plural(of(item));
    }

    private static String plural(String text) {
        return switch (text) {
            case "integer", "number", "boolean", "text", "signal", "any value" -> text + "s";
            default -> text.startsWith("list of ") ? "lists of " + text.substring(8) : text;
        };
    }

    /** {@code DataSet {inputs, targets}}; for an interface, what can be given. */
    private String object(Class<?> type) {
        List<String> constants = library.constants(type).stream().map(Enum::name).toList();
        if (!constants.isEmpty()) {
            return "one of " + String.join(", ", constants);
        }
        if (!type.getName().startsWith("com.merlab.")) {
            return "formula (not possible yet)";
        }
        String name = Library.shortName(type);
        if (Modifier.isAbstract(type.getModifiers())) {
            List<String> options = library.options(type);
            return options.isEmpty() ? "formula (not possible yet)"
                    : name + " {class, ...} with class one of " + String.join(", ", options);
        }
        Collection<String> fields = type == ModelInfo.class ? JsonToJava.MODEL_INFO : JsonToJava.setters(type).keySet();
        if (!fields.isEmpty()) {
            return name + " {" + String.join(", ", fields) + "}, only the ones that are needed";
        }
        return Arrays.stream(type.getConstructors()).max(Comparator.comparingInt(Constructor::getParameterCount))
                .map(constructor -> name + " {" + String.join(", ", given(constructor)) + "}").orElse(name);
    }
}
