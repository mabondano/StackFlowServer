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

import com.merlab.signals.core.Complex;
import com.merlab.signals.core.Signal;
import com.merlab.signals.core.SignalProcessor;
import com.merlab.signals.core.SignalProvider;
import com.merlab.signals.data.DataLoader;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.Set;

/** Turns what MerLabCore gives back into numbers, texts, lists and maps. */
final class JavaToJson {

    /** Methods without arguments that do something instead of telling something. */
    static final Set<String> NOT_STATE = Set.of("copy", "fit", "trainStep", "runInference", "hashCode", "toString", "getClass");

    /** Objects inside objects; deeper than any class of MerLabCore. */
    private static final int DEEPEST = 10;

    private JavaToJson() {
    }

    /** @param value anything; what cannot be shown, such as a function, becomes {@code null} */
    static Object value(Object value) {
        return value(value, 0);
    }

    private static Object value(Object value, int depth) {
        if (value == null || value instanceof Number || value instanceof Boolean || value instanceof String) {
            return value;
        }
        if (value instanceof Enum<?> constant) {
            return constant.name();
        }
        if (value instanceof Signal signal) {
            return List.copyOf(signal.getValues());
        }
        if (value instanceof Complex number) { // as on the stack
            return List.of(number.re, number.im);
        }
        if (value instanceof SignalProcessor.Complex2 number) {
            return List.of(number.re, number.im);
        }
        if (value instanceof Optional<?> optional) {
            return value(optional.orElse(null), depth);
        }
        if (value.getClass().isArray()) {
            List<Object> items = new ArrayList<>(Array.getLength(value));
            for (int i = 0; i < Array.getLength(value); i++) {
                items.add(value(Array.get(value, i), depth));
            }
            return items;
        }
        if (value instanceof Collection<?> items) {
            List<Object> list = new ArrayList<>(items.size());
            items.forEach(one -> list.add(value(one, depth)));
            return list;
        }
        if (value instanceof Map<?, ?> map) {
            return map(map, depth);
        }
        return isLibraryObject(value) && depth < DEEPEST ? fields(value, null, depth) : null;
    }

    /**
     * With other keys than texts and numbers, such as the edges of a graph, it becomes a list. A map without an order of its
     * own (such as {@code Map.copyOf}) changes its order from one start of Java to the next, so its entries are sorted by key.
     */
    private static Object map(Map<?, ?> map, int depth) {
        if (map.keySet().stream().allMatch(key -> key instanceof String || key instanceof Number || key instanceof Enum<?>)) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, one) -> result.put(key.toString(), value(one, depth)));
            return result;
        }
        List<Object> entries = new ArrayList<>();
        inOrder(map).forEach((key, one) -> {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("key", value(key, depth));
            entry.put("value", value(one, depth));
            entries.add(entry);
        });
        return entries;
    }

    /** The map itself if it keeps an order; otherwise its entries sorted by the text of their keys. */
    static Map<?, ?> inOrder(Map<?, ?> map) {
        if (map instanceof SequencedMap<?, ?>) {
            return map;
        }
        Map<Object, Object> sorted = new LinkedHashMap<>();
        map.entrySet().stream().sorted(Comparator.comparing(entry -> String.valueOf(entry.getKey())))
                .forEach(entry -> sorted.put(entry.getKey(), entry.getValue()));
        return sorted;
    }

    /** An object of MerLabCore that is not a function written in the code. */
    static boolean isLibraryObject(Object value) {
        return value != null && value.getClass().getName().startsWith("com.merlab.") && !value.getClass().isHidden();
    }

    /** Everything that can be read from an object, by name. */
    static Map<String, Object> state(Object value) {
        return fields(value, null, 0);
    }

    /** Like {@link #value}, for a record that also contains the algorithm itself: without it. */
    static Object valueWithout(Object result, Object algorithm) {
        return fields(result, algorithm, 0);
    }

    private static Map<String, Object> fields(Object value, Object without, int depth) {
        Map<String, Object> fields = new LinkedHashMap<>();
        List<Method> readers = value.getClass().isRecord()
                ? Arrays.stream(value.getClass().getRecordComponents()).map(RecordComponent::getAccessor).toList()
                : Arrays.stream(value.getClass().getMethods()).filter(JavaToJson::reads)
                        .sorted(Comparator.comparing(Method::getName)).toList();
        for (Method reader : readers) {
            try {
                reader.setAccessible(true); // public method of a class that is not public
                Object one = reader.invoke(value);
                Object shown = one == null || one == without || one == value ? null : value(one, depth + 1);
                if (shown != null) {
                    fields.put(name(reader), shown);
                }
            } catch (InvocationTargetException | IllegalAccessException e) {
                // nothing to read yet, for example before fit
            }
        }
        for (Field open : value.getClass().getFields()) { // a few small classes have no getters, such as Cluster
            if (!Modifier.isStatic(open.getModifiers())) {
                try {
                    open.setAccessible(true);
                    fields.putIfAbsent(open.getName(), value(open.get(value), depth + 1));
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e); // it is public
                }
            }
        }
        return fields;
    }

    private static boolean reads(Method method) {
        return method.getParameterCount() == 0 && method.getReturnType() != void.class && !method.isBridge()
                && !Modifier.isStatic(method.getModifiers()) && method.getDeclaringClass() != Object.class
                && !asks(method) && !AlgorithmEngine.ofEveryEnum(method);
    }

    /** Not a value of the object, but work: {@code getSignal} of a generator gives other random numbers each time, {@code load} reads. */
    static boolean asks(Method method) {
        return NOT_STATE.contains(method.getName())
                || method.getName().equals("getSignal") && SignalProvider.class.isAssignableFrom(method.getDeclaringClass())
                || method.getName().equals("load") && DataLoader.class.isAssignableFrom(method.getDeclaringClass());
    }

    /** {@code labels} for {@code getLabels}. */
    private static String name(Method reader) {
        String name = reader.getName();
        return name.matches("get[A-Z].*") ? Character.toLowerCase(name.charAt(3)) + name.substring(4) : name;
    }
}
