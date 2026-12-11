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

import com.merlab.signals.nn.processor.ActivationFunction;
import com.merlab.signals.nn.processor.ELUActivation;
import com.merlab.signals.nn.processor.LinearProcessor;
import com.merlab.signals.nn.processor.NeuralNetworkProcessor;
import com.merlab.signals.nn.processor.VectorActivationFunction;
import com.merlab.signals.nn.processor.VectorActivationFunctions;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * The names that the parameters have in the Java code. Reflection does not know them, but the class file does: Maven keeps
 * them for the debugger.
 */
final class ParameterNames {

    /** The class file of an interface has no names; a class that implements it does. */
    private static final Map<Class<?>, Class<?>> WRITTEN_IN = Map.of(ActivationFunction.class, ELUActivation.class,
            VectorActivationFunction.class, VectorActivationFunctions.SOFTMAX.getClass(),
            NeuralNetworkProcessor.class, LinearProcessor.class);

    private final Map<Class<?>, Map<String, List<String>>> read = new ConcurrentHashMap<>();

    List<String> of(Executable call) {
        Class<?> owner = call.getDeclaringClass();
        if (call.getParameterCount() == 0) {
            return List.of();
        }
        if (call instanceof Constructor<?> && owner.isRecord()
                && call.getParameterCount() == owner.getRecordComponents().length) {
            return Arrays.stream(owner.getRecordComponents()).map(RecordComponent::getName).toList();
        }
        String key = call instanceof Constructor<?> constructor ? "<init>" + Type.getConstructorDescriptor(constructor)
                : call.getName() + Type.getMethodDescriptor((Method) call);
        List<String> names = read.computeIfAbsent(owner, ParameterNames::read).get(key);
        if (names == null && WRITTEN_IN.containsKey(owner)) {
            names = read.computeIfAbsent(WRITTEN_IN.get(owner), ParameterNames::read).get(key);
        }
        if (names == null) { // compiled without them
            names = new ArrayList<>();
            for (int i = 1; i <= call.getParameterCount(); i++) {
                names.add("arg" + i);
            }
        }
        return names;
    }

    private static Map<String, List<String>> read(Class<?> type) {
        Map<String, List<String>> names = new HashMap<>();
        try (InputStream file = type.getResourceAsStream(
                type.getName().substring(type.getName().lastIndexOf('.') + 1) + ".class")) {
            if (file != null) {
                new ClassReader(file).accept(new Methods(names), ClassReader.SKIP_FRAMES);
            }
            return names;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static final class Methods extends ClassVisitor {

        private final Map<String, List<String>> names;

        Methods(Map<String, List<String>> names) {
            super(Opcodes.ASM9);
            this.names = names;
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                String[] exceptions) {
            int first = (access & Opcodes.ACC_STATIC) == 0 ? 1 : 0; // place 0 is "this"
            Map<Integer, String> variables = new TreeMap<>();
            return new MethodVisitor(Opcodes.ASM9) {
                @Override
                public void visitLocalVariable(String variable, String type, String generic, Label start, Label end,
                        int place) {
                    variables.putIfAbsent(place, variable);
                }

                @Override
                public void visitEnd() {
                    List<String> found = new ArrayList<>();
                    int place = first;
                    for (Type argument : Type.getArgumentTypes(descriptor)) {
                        found.add(variables.get(place));
                        place += argument.getSize();
                    }
                    if (!found.contains(null)) {
                        names.put(name + descriptor, found);
                    }
                }
            };
        }
    }
}
