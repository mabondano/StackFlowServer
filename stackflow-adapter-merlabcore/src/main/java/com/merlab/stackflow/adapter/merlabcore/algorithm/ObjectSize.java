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

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * About how many bytes an object of MerLabCore needs, with everything it holds (H2.2). It looks into arrays, lists, maps and
 * the classes of MerLabCore; everything else counts as a small object.
 */
final class ObjectSize {

    private static final int OBJECT = 16;
    private static final int REFERENCE = 4;
    private static final int ENTRY = 48;

    private final Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Deque<Object> open = new ArrayDeque<>();
    private long bytes;

    private ObjectSize() {
    }

    static long of(Object... roots) {
        ObjectSize size = new ObjectSize();
        for (Object root : roots) {
            size.add(root);
        }
        while (!size.open.isEmpty()) {
            size.measure(size.open.pop());
        }
        return size.bytes;
    }

    private void add(Object value) {
        if (value instanceof Number || value instanceof Boolean || value instanceof Character) {
            bytes += OBJECT + Long.BYTES;
        } else if (value != null && !(value instanceof Enum<?>) && !(value instanceof Class<?>) && seen.add(value)) {
            open.push(value);
        }
    }

    private void measure(Object value) {
        bytes += OBJECT;
        if (value instanceof String text) {
            bytes += OBJECT + text.length();
        } else if (value.getClass().isArray()) {
            array(value);
        } else if (value instanceof Collection<?> all) {
            bytes += (long) REFERENCE * all.size();
            all.forEach(this::add);
        } else if (value instanceof Map<?, ?> map) {
            bytes += (long) ENTRY * map.size();
            map.forEach((key, one) -> {
                add(key);
                add(one);
            });
        } else if (value.getClass().getName().startsWith("com.merlab.")) {
            for (Class<?> type = value.getClass(); type != Object.class; type = type.getSuperclass()) {
                fields(type, value);
            }
        }
    }

    private void array(Object array) {
        int length = Array.getLength(array);
        Class<?> part = array.getClass().getComponentType();
        bytes += (long) length * width(part);
        if (!part.isPrimitive()) {
            for (Object one : (Object[]) array) {
                add(one);
            }
        }
    }

    private void fields(Class<?> type, Object owner) {
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            bytes += width(field.getType());
            if (!field.getType().isPrimitive() && field.trySetAccessible()) {
                try {
                    add(field.get(owner));
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e); // it has just been made accessible
                }
            }
        }
    }

    private static int width(Class<?> type) {
        if (!type.isPrimitive()) {
            return REFERENCE;
        }
        if (type == long.class || type == double.class) {
            return Long.BYTES;
        }
        if (type == int.class || type == float.class) {
            return Integer.BYTES;
        }
        return type == boolean.class || type == byte.class ? 1 : Short.BYTES;
    }
}
