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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.AlgorithmShape.Call;
import com.merlab.stackflow.domain.ml.AlgorithmShape.Input;
import com.merlab.stackflow.ports.TrainedAlgorithm;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Runs the algorithms of MerLabCore (E4.7, DA-012). One for the whole server: it keeps only what it has read from the
 * classes, and every run creates its own objects, so several can run at the same time.
 */
public final class AlgorithmEngine {

    /** Name of the constructor in an {@link AlgorithmShape}. */
    static final String NEW = "new";

    final Library library;
    final ParameterNames names = new ParameterNames();
    final JsonToJava values;
    final Trainers trainers;
    private final TypeText types;
    private final FileFolder folder;

    /**
     * @param algorithms full names of the classes that calculate
     * @param components full names of the classes that help them
     * @param access     what they may reach outside their own numbers
     * @param formulas   calculates the functions that a request writes in RPN
     */
    public AlgorithmEngine(Collection<String> algorithms, Collection<String> components, ServerAccess access,
            RpnFormulas formulas) {
        library = new Library(Stream.concat(algorithms.stream(), components.stream()).toList());
        folder = new FileFolder(access.files());
        values = new JsonToJava(library, names, folder, new AllowedHosts(access.httpHosts()),
                access.database(), access.nativeModels(), formulas);
        trainers = new Trainers(algorithms.stream().map(library::algorithm).toList());
        types = new TypeText(library, names);
    }

    /** What the algorithm asks for. */
    public AlgorithmShape describe(String algorithm) {
        Class<?> type = library.algorithm(algorithm);
        List<Call> create = new ArrayList<>(constants(type).stream().map(name -> new Call(name, List.of())).toList());
        Arrays.stream(type.getConstructors()).sorted(Comparator.comparingInt(Executable::getParameterCount))
                .forEach(constructor -> create.add(describe(NEW, constructor)));
        List<Method> methods = Arrays.stream(type.getMethods()).filter(AlgorithmEngine::callable)
                .sorted(Comparator.comparing(Method::getName).thenComparing(Method::getParameterCount)).toList();
        methods.stream().filter(method -> creates(method, type))
                .forEach(method -> create.add(describe(method.getName(), method)));
        List<Call> actions = new ArrayList<>();
        methods.stream().filter(method -> !creates(method, type))
                .forEach(method -> actions.add(new Call(method.getName(), inputs(type, method, 0))));
        if (methods.stream().noneMatch(method -> method.getName().equals(Trainers.TRAIN))) {
            trainers.of(type).stream().findFirst().ifPresent(trainer -> trainers.methods(trainer, type)
                    .forEach(method -> actions.add(new Call(Trainers.TRAIN, inputs(method, 1),
                            Arrays.stream(trainer.getConstructors())
                                    .max(Comparator.comparingInt(Executable::getParameterCount))
                                    .map(constructor -> inputs(constructor, 0)).orElse(List.of())))));
        }
        return new AlgorithmShape(create, actions.stream().distinct().toList());
    }

    private Call describe(String name, Executable call) {
        return new Call(name, inputs(call, 0));
    }

    private List<Input> inputs(Executable call, int fixed) {
        return inputs(null, call, fixed);
    }

    private List<Input> inputs(Class<?> owner, Executable call, int fixed) {
        List<String> all = names.of(call);
        List<Input> inputs = new ArrayList<>();
        for (int i = fixed; i < all.size(); i++) {
            if (!JsonToJava.ownedByServer(call, all, i)) {
                inputs.add(new Input(all.get(i), types.of(JsonToJava.typeOf(owner, call, i))));
            }
        }
        return inputs;
    }

    /** The functions of an enum such as {@code ActivationFunctions}, for the field {@code create}; none for the others. */
    static List<String> constants(Class<?> type) {
        return type.isEnum() ? Arrays.stream(type.getEnumConstants()).map(one -> ((Enum<?>) one).name()).toList() : List.of();
    }

    /** A method for the list of actions; what only tells something is in the state at the end. */
    private static boolean callable(Method method) {
        if (method.isBridge() || method.getDeclaringClass() == Object.class || ofEveryEnum(method) || method.getName().equals("main")
                || Stream.of("equals", "hashCode", "toString", "copy").anyMatch(method.getName()::equals)) {
            return false;
        }
        return method.getParameterCount() > 0 || method.getReturnType() == void.class
                || Modifier.isStatic(method.getModifiers()) || JavaToJson.asks(method);
    }

    static boolean ofEveryEnum(Method method) {
        return method.getDeclaringClass() == Enum.class || method.getDeclaringClass().isEnum()
                && (method.getName().equals("values") || method.getName().equals("valueOf"));
    }

    static boolean creates(Method method, Class<?> type) {
        return Modifier.isStatic(method.getModifiers()) && type.isAssignableFrom(method.getReturnType());
    }

    /** The methods of this name; without an object only the static ones. */
    static List<Method> methods(Class<?> type, String name, boolean created) {
        return Arrays.stream(type.getMethods()).filter(method -> method.getName().equals(name)
                && method.getDeclaringClass() != Object.class && !method.isBridge() && !name.equals("main")
                && (created || Modifier.isStatic(method.getModifiers()))).toList();
    }

    /** Names for an error message. */
    static String possible(AlgorithmShape shape) {
        return new TreeSet<>(shape.actions().stream().map(Call::name).toList()).toString();
    }

    /**
     * Checks a run without calculating: the names, the types and the actions.
     *
     * @throws ValidationFailedException if something does not fit; the detail says where and what is expected
     * @throws UnprocessableResultException if an object of the request cannot be created, for example from a missing file
     */
    public void check(AlgorithmRun run) {
        calculate(() -> new AlgorithmSession(this, run, true).run());
    }

    /**
     * Runs it.
     *
     * @throws ValidationFailedException like {@link #check}
     * @throws UnprocessableResultException if MerLabCore cannot calculate with the values
     */
    public AlgorithmOutcome run(AlgorithmRun run) {
        return calculate(() -> new AlgorithmSession(this, run, false).run());
    }

    /** As {@link #run}, but the algorithm stays. */
    public TrainedAlgorithm.Training train(AlgorithmRun run) {
        AlgorithmSession session = new AlgorithmSession(this, run, false);
        return new TrainedAlgorithm.Training(calculate(session::run), new TrainedAlgorithm() {

            @Override
            public AlgorithmOutcome run(List<AlgorithmRun.Action> actions) {
                return calculate(() -> session.goOn(actions));
            }

            @Override
            public long bytes() {
                return session.bytes();
            }
        });
    }

    private AlgorithmOutcome calculate(Supplier<AlgorithmOutcome> work) {
        try {
            return guard(work);
        } catch (UnprocessableResultException e) {
            throw new UnprocessableResultException(folder.hide(e.getMessage()), e.getCause());
        }
    }

    private static <T> T guard(Supplier<T> work) {
        try {
            return work.get();
        } catch (InputProblem problem) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail(problem.field(), problem.getMessage())));
        }
    }

    /** Values by name; a missing object is an empty one. */
    static Map<String, Object> orEmpty(Map<String, Object> values) {
        return values == null ? Map.of() : values;
    }
}
