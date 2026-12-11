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

import com.merlab.signals.persistence.DatabaseManager;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** The classes of MerLabCore by name: all of its catalog, algorithms and components. */
final class Library {

    private final Map<String, Class<?>> byFullName = new HashMap<>();
    private final Map<String, List<Class<?>>> byShortName = new HashMap<>();

    /** @param classNames full names; a class that does not load is left out */
    Library(Collection<String> classNames) {
        for (String name : classNames) {
            try {
                Class<?> type = Class.forName(name, false, Library.class.getClassLoader());
                byFullName.put(name, type);
                byShortName.computeIfAbsent(type.getSimpleName(), key -> new ArrayList<>()).add(type);
            } catch (ClassNotFoundException | LinkageError e) {
                // the catalog still lists it; it cannot be used
            }
        }
    }

    Class<?> algorithm(String fullName) {
        return byFullName.get(fullName);
    }

    /** A class, or one of its static methods that creates something. */
    record Named(Class<?> type, String method) {
    }

    /**
     * Finds {@code LeakyReLUActivation}, {@code com.merlab…LeakyReLUActivation}, {@code GPT2Processor.Config} or
     * {@code NeuralODEProcessor.neuralDynamics}.
     *
     * @param wanted chooses between two classes with the same short name
     */
    Named find(String name, Class<?> wanted, String at) {
        Class<?> type = type(name, wanted, at);
        if (type != null) {
            return new Named(type, null);
        }
        int dot = name.lastIndexOf('.');
        type = dot < 0 ? null : type(name.substring(0, dot), null, at);
        if (type == null) {
            throw new InputProblem(at, "there is no class " + name + " in MerLabCore");
        }
        return new Named(type, name.substring(dot + 1));
    }

    private Class<?> type(String name, Class<?> wanted, String at) {
        if (byFullName.containsKey(name)) {
            return byFullName.get(name);
        }
        List<Class<?>> found = byShortName.getOrDefault(name, List.of());
        if (found.size() > 1 && wanted != null) {
            found = found.stream().filter(wanted::isAssignableFrom).toList();
        }
        if (found.size() > 1) {
            throw new InputProblem(at, "there are several; use the full name: "
                    + String.join(" or ", found.stream().map(Class::getName).toList()));
        }
        if (!found.isEmpty()) {
            return found.get(0);
        }
        int dot = name.lastIndexOf('.');
        Class<?> outer = dot < 0 ? null : type(name.substring(0, dot), null, at);
        return outer == null ? null : Arrays.stream(outer.getClasses())
                .filter(inner -> inner.getSimpleName().equals(name.substring(dot + 1))).findFirst().orElse(null);
    }

    /** The user must not make the server connect to any address. */
    static boolean opensDatabase(Class<?> type) {
        return type.getPackageName().equals(DatabaseManager.class.getPackageName());
    }

    /** What can be given for an interface: constants of an enum, or names for the field {@code class}. */
    List<String> options(Class<?> wanted) {
        List<String> options = new ArrayList<>();
        for (Class<?> type : sorted()) {
            for (Class<?> one : Stream.concat(Stream.of(type), Arrays.stream(type.getClasses())).distinct().toList()) {
                if (one != wanted && wanted.isAssignableFrom(one) && !Modifier.isAbstract(one.getModifiers())
                        && one.getConstructors().length > 0 && !opensDatabase(one)) {
                    options.add(shortName(one));
                }
            }
            for (Method method : type.getMethods()) {
                if (Modifier.isStatic(method.getModifiers()) && method.getReturnType() != type
                        && wanted.isAssignableFrom(method.getReturnType())) {
                    options.add(shortName(type) + "." + method.getName());
                }
            }
        }
        return options;
    }

    /** The constants of the enums of MerLabCore that implement an interface, such as {@code TANH}. */
    List<Enum<?>> constants(Class<?> wanted) {
        return sorted().stream().filter(type -> type.isEnum() && wanted.isAssignableFrom(type))
                .flatMap(type -> Arrays.stream(type.getEnumConstants())).<Enum<?>>map(value -> (Enum<?>) value).toList();
    }

    private List<Class<?>> sorted() {
        return byFullName.values().stream().sorted((a, b) -> a.getName().compareTo(b.getName())).toList();
    }

    /** {@code GPT2Processor.Config} for a class inside another one. */
    static String shortName(Class<?> type) {
        return type.getDeclaringClass() == null ? type.getSimpleName()
                : shortName(type.getDeclaringClass()) + "." + type.getSimpleName();
    }
}
