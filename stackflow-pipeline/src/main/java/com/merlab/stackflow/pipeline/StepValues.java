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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome.ActionResult;
import com.merlab.stackflow.domain.pipeline.ConfigNames;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Values on their way between the configuration, the algorithms and the stack (GSM3.1, DISENO_GSM §2). Plain Java.
 */
final class StepValues {

    private static final String STACK = "stack";

    private StepValues() {
    }

    /**
     * A plain value as a stack element: a number, a text, yes or no as a text, a list of numbers as a {@code VECTOR}, and
     * a table as a {@code DATASET} whose rows have only inputs.
     *
     * @param name what it is, for the message
     * @throws ConflictException if the stack has no type for it
     */
    static StackElement toElement(String name, Object value) {
        try {
            if (value instanceof Number number) {
                return StackElement.scalar(number.doubleValue());
            }
            if (value instanceof String || value instanceof Boolean) {
                return StackElement.text(value.toString());
            }
            if (value instanceof Collection<?> rows && !rows.isEmpty()
                    && rows.stream().allMatch(Collection.class::isInstance)) {
                return new StackElement(ElementType.DATASET, null,
                        Map.of("inputs", rows, "targets", rows.stream().map(row -> List.of()).toList()), null);
            }
            if (value instanceof Collection<?>) {
                return new StackElement(ElementType.VECTOR, null, value, null);
            }
        } catch (IllegalArgumentException e) {
            throw new ConflictException(name + " cannot go on the stack: " + e.getMessage());
        }
        throw new ConflictException(name + " cannot go on the stack: it must be a number, a text, a list or a table");
    }

    /** Whether something in it is {@code "$stack"} or a part of it. */
    static boolean usesStack(Object value) {
        if (value instanceof Map<?, ?> map) {
            return map.values().stream().anyMatch(StepValues::usesStack);
        }
        if (value instanceof Collection<?> list) {
            return list.stream().anyMatch(StepValues::usesStack);
        }
        String name = ConfigNames.placeholder(value);
        return name != null && (name.equals(STACK) || name.startsWith(STACK + "."));
    }

    /**
     * The same value with every {@code "$name"} replaced.
     *
     * @param top the top of the stack; {@code null} if it is empty
     * @throws ConflictException if the configuration or the stack does not have it
     */
    static Object fill(Object value, Map<String, Object> config, StackElement top) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> filled = new LinkedHashMap<>();
            map.forEach((key, one) -> filled.put(String.valueOf(key), fill(one, config, top)));
            return filled;
        }
        if (value instanceof Collection<?> list) {
            List<Object> filled = new ArrayList<>(list.size());
            list.forEach(one -> filled.add(fill(one, config, top)));
            return filled;
        }
        String name = ConfigNames.placeholder(value);
        if (name == null) {
            return value;
        }
        if (usesStack(value)) {
            return fromStack(name, top);
        }
        if (!config.containsKey(name)) {
            throw new ConflictException("config has no " + name);
        }
        return config.get(name);
    }

    private static Object fromStack(String name, StackElement top) {
        if (top == null) {
            throw new ConflictException("$" + name + " needs something on the stack, and it is empty");
        }
        if (name.equals(STACK)) {
            return top.value();
        }
        if (top.type() != ElementType.DATASET) {
            throw new ConflictException("$" + name + " needs a DATASET on top of the stack, not a " + top.type());
        }
        return ((Map<?, ?>) top.value()).get(name.substring(STACK.length() + 1));
    }

    /**
     * What an algorithm puts on the stack.
     *
     * @param output path in {@code {"results":[{"name":…,"value":…}],"state":{…}}}, such as {@code state.labels} or
     *               {@code results[0].value}; {@code null} for the value of the last action that gives one
     * @return {@code null} if there is nothing to put there
     */
    static StackElement output(AlgorithmOutcome outcome, String output) {
        if (output == null) {
            Object last = null;
            for (ActionResult result : outcome.results()) {
                last = result.value() == null ? last : result.value();
            }
            return last == null ? null : toElement("the result (choose another one with output)", last);
        }
        Object found = Map.of("state", outcome.state(), "results",
                outcome.results().stream().map(StepValues::asMap).toList());
        for (String part : output.strip().replace("[", ".").replace("]", "").split("\\.")) {
            found = child(found, part);
            if (found == null) {
                throw new ConflictException("output " + output + " does not exist; state has "
                        + outcome.state().keySet());
            }
        }
        return toElement("output " + output, found);
    }

    private static Map<String, Object> asMap(ActionResult result) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", result.name());
        map.put("value", result.value());
        map.put("errors", result.errors());
        return map;
    }

    private static Object child(Object parent, String name) {
        if (parent instanceof Map<?, ?> map) {
            return map.get(name);
        }
        if (parent instanceof List<?> list && name.matches("[0-9]{1,9}")) {
            int index = Integer.parseInt(name);
            return index < list.size() ? list.get(index) : null;
        }
        return null;
    }

    /** The single numbers an algorithm gives: the results of its actions and what can be read from it. */
    static Map<String, Double> metrics(AlgorithmOutcome outcome) {
        Map<String, Double> metrics = new LinkedHashMap<>();
        outcome.state().forEach((name, value) -> addNumber(metrics, name, value));
        outcome.results().forEach(result -> addNumber(metrics, result.name(), result.value()));
        return metrics;
    }

    private static void addNumber(Map<String, Double> metrics, String name, Object value) {
        if (value instanceof Number number && Double.isFinite(number.doubleValue())) {
            metrics.put(name, number.doubleValue());
        }
    }
}
