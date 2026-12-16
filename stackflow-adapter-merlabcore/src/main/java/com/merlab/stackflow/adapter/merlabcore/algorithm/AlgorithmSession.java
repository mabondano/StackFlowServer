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

import com.merlab.signals.data.DataSet;
import com.merlab.signals.persistence.DatabaseManager;
import com.merlab.signals.reporter.ModelReporter;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome.ActionResult;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmRun.Action;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One {@link AlgorithmRun}. As a rehearsal it only converts the values and follows the types, without calculating. */
final class AlgorithmSession {

    /** Most points of an error curve. */
    private static final int MOST_ERRORS = 10_000;

    private final AlgorithmEngine engine;
    private AlgorithmRun run;
    private final boolean rehearsal;

    /** The algorithm, and its class: in a rehearsal there is only the class. */
    private Object self;
    private Class<?> type;
    private boolean created;

    /** The ones that this run got; StackFlow stores their signals. */
    private final List<ServerDatabase> databases = new ArrayList<>();

    /** Only for the classes that chain steps. */
    private ServerPipeline pipeline;

    /** What the last action gave back, if it is another object of MerLabCore: the next one may be meant for it. */
    private Object other;
    private Class<?> otherType;

    AlgorithmSession(AlgorithmEngine engine, AlgorithmRun run, boolean rehearsal) {
        this.engine = engine;
        this.run = run;
        this.rehearsal = rehearsal;
        this.type = engine.library.algorithm(run.algorithm());
    }

    AlgorithmOutcome run() {
        create();
        if (!created && run.actions().isEmpty()) {
            throw new InputProblem("actions", "must not be empty; possible: "
                    + AlgorithmEngine.possible(engine.describe(run.algorithm())));
        }
        List<ActionResult> results = new ArrayList<>();
        for (Action action : run.actions()) {
            results.add(perform(action, "actions[" + results.size() + "]"));
        }
        run = new AlgorithmRun(run.algorithm(), null, null, List.of()); // a trained one does not keep its data
        return outcome(results);
    }

    /** Uses what it has learned (H2.2). Afterwards it is the same algorithm as before, also if an action gave another one. */
    synchronized AlgorithmOutcome goOn(List<Action> actions) {
        Object selfBefore = self;
        Class<?> typeBefore = type;
        Object otherBefore = other;
        Class<?> otherTypeBefore = otherType;
        databases.clear();
        try {
            List<ActionResult> results = new ArrayList<>();
            for (Action action : actions) {
                results.add(perform(action, action.name()));
            }
            return outcome(results);
        } finally {
            self = selfBefore;
            type = typeBefore;
            other = otherBefore;
            otherType = otherTypeBefore;
        }
    }

    /** About how much memory the algorithm needs. */
    synchronized long bytes() {
        return ObjectSize.of(self, other);
    }

    private AlgorithmOutcome outcome(List<ActionResult> results) {
        Map<String, Object> state = new LinkedHashMap<>(self == null ? Map.of() : JavaToJson.state(self));
        if (pipeline != null) {
            state.put("signalStack", pipeline.stack());
        }
        return new AlgorithmOutcome(results, state, databases.stream().flatMap(one -> one.signals().stream()).toList());
    }

    private void create() {
        if (type.isEnum()) {
            self = Arrays.stream(type.getEnumConstants()).filter(one -> ((Enum<?>) one).name().equals(run.create()))
                    .findFirst().orElseThrow(() -> new InputProblem("create",
                            "must be one of " + AlgorithmEngine.constants(type)));
            created = true;
            return;
        }
        List<Executable> ways = new ArrayList<>();
        Map<String, Object> params = AlgorithmEngine.orEmpty(run.params());
        if (run.create() != null && !run.create().equals(AlgorithmEngine.NEW)) {
            ways.addAll(JsonToJava.makers(type, run.create(), type));
            if (ways.isEmpty()) {
                throw new InputProblem("create", "must be one of " + engine.describe(run.algorithm()).create().stream()
                        .map(call -> call.name()).distinct().toList());
            }
        } else {
            for (Constructor<?> constructor : type.getConstructors()) {
                if (run.params() != null || run.create() != null || engine.values.given(constructor, 0).isEmpty()) {
                    ways.add(constructor);
                }
            }
            if (ways.isEmpty()) {
                if (!params.isEmpty()) {
                    throw new InputProblem("params", "are not possible: its functions are called directly");
                }
                return; // only its static functions can be called
            }
        }
        JsonToJava.Call<Executable> call = engine.values.choose(ways, params, 0, "params");
        created = true;
        if (!rehearsal) {
            Object[] arguments = call.arguments();
            pipeline = ServerPipeline.of(type, engine.names.of(call.target()), arguments);
            self = type == DatabaseManager.class
                    ? new ServerDatabase((String) arguments[0], (String) arguments[1], (String) arguments[2])
                    : Calls.invoke(call.target(), null, arguments, "params");
            remember(self);
            remember(arguments);
        }
    }

    private void remember(Object... values) {
        for (Object value : values) {
            if (value instanceof ServerDatabase database) {
                databases.add(database);
            }
        }
    }

    private ActionResult perform(Action action, String at) {
        String name = action.name();
        List<Method> own = AlgorithmEngine.methods(type, name, created);
        boolean trains = name.equals(Trainers.TRAIN) && created && (own.isEmpty() || action.trainer() != null)
                && !engine.trainers.of(type).isEmpty();
        if (trains) {
            return train(action, at);
        }
        if (action.trainer() != null || action.trainerParams() != null || action.errorEvery() != null) {
            throw new InputProblem(at, "trainer, trainerParams and errorEvery are only for an algorithm with a trainer");
        }
        if (own.isEmpty() && otherType != null && !AlgorithmEngine.methods(otherType, name, true).isEmpty()) {
            self = other;
            type = otherType;
            own = AlgorithmEngine.methods(type, name, true);
        }
        if (own.isEmpty()) {
            if (!AlgorithmEngine.methods(type, name, true).isEmpty()) {
                throw new InputProblem("params", "are missing; " + name + " needs a created algorithm");
            }
            throw new InputProblem(at + ".name", "there is no " + name + "; possible: "
                    + AlgorithmEngine.possible(engine.describe(run.algorithm())));
        }
        JsonToJava.Call<Method> call = engine.values.choose(type, own, action.data(), 0, at + ".data");
        if (pipeline != null && name.equals(ServerPipeline.RUN)) {
            return new ActionResult(name, Calls.calculate(() -> pipeline.run(self), at), null);
        }
        if (type == ModelReporter.class && !rehearsal) { // its result is the text
            return new ActionResult(name,
                    PrintedText.of(() -> Calls.invoke(call.target(), null, call.arguments(), at)), null);
        }
        Object result = null;
        if (!rehearsal) {
            Object target = Modifier.isStatic(call.target().getModifiers()) ? null : self;
            remember(call.arguments());
            result = Calls.invoke(call.target(), target, call.arguments(), at);
        }
        return new ActionResult(name, take(result, call.target()), null);
    }

    /** Another class trains it. */
    private ActionResult train(Action action, String at) {
        List<Class<?>> trainers = engine.trainers.of(type);
        Class<?> trainer = action.trainer() == null ? trainers.get(0) : trainers.stream()
                .filter(one -> one.getSimpleName().equals(action.trainer()) || one.getName().equals(action.trainer()))
                .findFirst().orElseThrow(() -> new InputProblem(at + ".trainer",
                        "must be one of " + trainers.stream().map(Class::getSimpleName).toList()));
        JsonToJava.Call<Constructor<?>> maker = engine.values.choose(Arrays.asList(trainer.getConstructors()),
                AlgorithmEngine.orEmpty(action.trainerParams()), 0, at + ".trainerParams");
        JsonToJava.Call<Method> call =
                engine.values.choose(engine.trainers.methods(trainer, type), action.data(), 1, at + ".data");
        int epochs = action.errorEvery() == null ? -1 : epochs(action, trainer, call, at + ".errorEvery");
        if (rehearsal) {
            return new ActionResult(action.name(), take(null, call.target()), null);
        }
        Object teacher = Calls.invoke(maker.target(), null, maker.arguments(), at + ".trainerParams");
        if (epochs < 0) {
            return new ActionResult(action.name(), take(teach(teacher, call, at), call.target()), null);
        }
        List<Double> errors = new ArrayList<>();
        int all = (int) call.arguments()[epochs];
        for (int done = 0; done < all; done += action.errorEvery()) {
            call.arguments()[epochs] = Math.min(action.errorEvery(), all - done);
            take(teach(teacher, call, at), call.target());
            errors.add(Trainers.error(self, (DataSet) call.arguments()[1], at + ".errorEvery"));
        }
        return new ActionResult(action.name(), null, errors);
    }

    private Object teach(Object teacher, JsonToJava.Call<Method> call, String at) {
        call.arguments()[0] = self;
        return Calls.invoke(call.target(), teacher, call.arguments(), at);
    }

    /** The place of the argument {@code epochs}, if the error can be measured in between. */
    private int epochs(Action action, Class<?> trainer, JsonToJava.Call<Method> call, String at) {
        int place = engine.names.of(call.target()).indexOf("epochs");
        if (!Trainers.STEADY.contains(trainer) || place < 0 || !(call.arguments()[1] instanceof DataSet)) {
            throw new InputProblem(at, "is not possible with " + trainer.getSimpleName()
                    + ": training in parts would give another result");
        }
        int every = action.errorEvery();
        int all = (int) call.arguments()[place];
        if (every < 1 || all / every > MOST_ERRORS) {
            throw new InputProblem(at, "must be at least 1, and give at most " + MOST_ERRORS + " errors");
        }
        return place;
    }

    /**
     * Keeps what an action gave back.
     *
     * @return what the user sees of it; {@code null} if it is the algorithm itself, which is in the state at the end
     */
    private Object take(Object result, Method method) {
        Class<?> declared = method.getReturnType();
        if (rehearsal) {
            if (declared != type && declared.getName().startsWith("com.merlab.")) {
                otherType = declared;
            }
            return null;
        }
        if (type.isInstance(result) && created) {
            self = result;
            return null;
        }
        if (!JavaToJson.isLibraryObject(result)) {
            return JavaToJson.value(result);
        }
        other = result;
        otherType = result.getClass();
        if (created && result.getClass().isRecord()) {
            for (RecordComponent part : result.getClass().getRecordComponents()) {
                if (part.getType() == type) { // a training result brings the trained algorithm
                    part.getAccessor().setAccessible(true);
                    self = Calls.invoke(part.getAccessor(), result, new Object[0], "actions");
                    return JavaToJson.valueWithout(result, self);
                }
            }
        }
        return JavaToJson.value(result);
    }
}
