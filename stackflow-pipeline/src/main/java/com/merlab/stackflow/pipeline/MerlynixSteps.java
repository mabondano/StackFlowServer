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

import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ProgramFailedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.merlynix.ProgramAlert;
import com.merlab.stackflow.domain.merlynix.ProgramParam;
import com.merlab.stackflow.domain.merlynix.ProgramResult;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.MerlynixEngine;
import com.merlab.stackflow.ports.MerlynixPort;
import com.merlab.stackflow.ports.MerlynixProgram;
import com.merlab.stackflow.storage.dao.MerlynixProgramDao;
import com.merlab.stackflow.storage.entity.MerlynixPrograms;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Steps {@code MERLYNIX} of a pipeline (N2.2, DA-029): the program stands in {@code params.code}. MerLabCore calculates the
 * operations and the algorithms of a program; a saved model predicts as in {@code POST /ml/models/{id}/predict}.
 */
@ApplicationScoped
public class MerlynixSteps {

    /** Field of {@code params} with the text of the program. */
    public static final String CODE = "code";

    /** Last call of an algorithm that asks for what it has learned, such as {@code read(output: "state.labels")}. */
    static final String READ = "read";

    static final String PREDICT = "predict";
    static final String INPUTS = "inputs";

    private static final Pattern MODEL = Pattern.compile("model:([1-9][0-9]{0,17})");
    private static final Pattern PROGRAM = Pattern.compile("program:([1-9][0-9]{0,17})");
    private static final String CONSTRUCTOR = "new";
    private static final int PARSED = 100;

    /** Whether the program of this thread must end; {@code null} if there is none. */
    private static final ThreadLocal<BooleanSupplier> RUNNING = new ThreadLocal<>();

    private final MerlynixPort merlynix;
    private final MerLabCorePort merLabCore;
    private final MLCoreService mlCore;
    private final MerlynixProgramDao programs;

    /** Libraries by their text, because an expression may call a function very often. */
    private final Map<String, MerlynixProgram> parsed = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, MerlynixProgram> eldest) {
            return size() > PARSED;
        }
    });

    @Inject
    public MerlynixSteps(MerlynixPort merlynix, MerLabCorePort merLabCore, MLCoreService mlCore,
            MerlynixProgramDao programs) {
        this.programs = programs;
        this.merlynix = merlynix;
        this.merLabCore = merLabCore;
        this.mlCore = mlCore;
    }

    /** What a program did. */
    record Done(ProgramResult result, List<String> saved, Map<String, Double> metrics) {
    }

    /**
     * Copies saved programs into their steps ({@code "operation":"program:3"} without {@code code}), so that a stored
     * version always calculates the same, also after the program was changed (N2.3).
     */
    public PipelineDefinition fill(PipelineDefinition definition) {
        return new PipelineDefinition(definition.steps().stream().map(step -> {
            Map<String, Object> params = step.kind() == StepKind.MERLYNIX ? fill(step.operation(), step.params()) : null;
            return params == null ? step : new PipelineStep(step.kind(), step.operation(), params);
        }).toList());
    }

    /** @return {@code null} if there is nothing to copy */
    public Map<String, Object> fill(String operation, Map<String, Object> params) {
        Matcher saved = PROGRAM.matcher(operation == null ? "" : operation);
        if (params.containsKey(CODE) || !saved.matches()) {
            return null;
        }
        MerlynixPrograms program = programs.findById(Long.parseLong(saved.group(1)));
        if (program == null) {
            return null; // read() says it
        }
        Map<String, Object> filled = new LinkedHashMap<>(params);
        filled.put(CODE, program.getCode());
        return filled;
    }

    /** @throws ValidationFailedException (400) with the detail {@code params.code}, its line and its column */
    MerlynixProgram read(PipelineStep step) {
        if (!(step.params().get(CODE) instanceof String code)) {
            throw PROGRAM.matcher(step.operation()).matches() ? invalid("operation", "there is no " + step.operation()
                    + "; GET /merlynix/programs lists them") : invalid("params." + CODE,
                            "a step MERLYNIX needs the text of a program here, or program:3 in operation");
        }
        Set<String> others = step.params().keySet().stream().filter(name -> !CODE.equals(name))
                .collect(Collectors.toSet());
        if (!others.isEmpty()) {
            throw invalid("params." + others.iterator().next(), "unknown; a step MERLYNIX only has " + CODE
                    + ", and the values of param come from config");
        }
        MerlynixProgram program = parse(code, "params." + CODE);
        if (program.name() == null) {
            throw invalid("params." + CODE, "the program has only functions; a step needs a pipeline ... end");
        }
        return program;
    }

    /** @param field name of the field with the program, for the details */
    MerlynixProgram parse(String code, String field) {
        try {
            return merlynix.parse(code, new Engine(null, () -> false));
        } catch (ValidationFailedException e) {
            throw new ValidationFailedException(e.getMessage(),
                    e.details().stream().map(detail -> new ErrorDetail(field, detail.message())).toList());
        }
    }

    /** @param inputs as many as the program wants, the last one from the top of the stack */
    Done run(MerlynixProgram program, List<StackElement> inputs, Map<String, Object> config, StepStorage storage,
            BooleanSupplier stopped) {
        Map<String, StackElement> values = new HashMap<>();
        for (ProgramParam param : program.params()) {
            if (config.containsKey(param.name())) {
                values.put(param.name(), StepValues.toElement("config." + param.name(), config.get(param.name())));
            }
        }
        Engine engine = new Engine(storage, stopped);
        BooleanSupplier before = RUNNING.get();
        RUNNING.set(stopped);
        try {
            return new Done(merlynix.run(program, inputs, values, engine), engine.saved, engine.metrics);
        } catch (ProgramFailedException e) {
            if (stopped.getAsBoolean()) { // inside a function of another program
                return new Done(new ProgramResult(List.of(), List.of()), engine.saved, engine.metrics);
            }
            throw e;
        } finally {
            if (before == null) {
                RUNNING.remove();
            } else {
                RUNNING.set(before);
            }
        }
    }

    static BooleanSupplier running() {
        return RUNNING.get();
    }

    /** One function of a saved program; it cannot save anything (N2.4). */
    StackElement call(String code, String function, List<StackElement> values, BooleanSupplier stopped) {
        MerlynixProgram program = parsed.get(code);
        if (program == null) {
            program = parse(code, CODE); // not under the lock: it may ask for functions of other programs
            parsed.put(code, program);
        }
        return merlynix.call(program, function, values, new Engine(null, stopped));
    }

    /** A line for the events of a job. */
    static String describe(ProgramAlert alert) {
        return alert.signal() + ": " + alert.message();
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }

    /** Of one check or one run. */
    private final class Engine implements MerlynixEngine {

        private final StepStorage storage;
        private final BooleanSupplier stopped;
        private Map<String, OperationDescriptor> operations;
        private final List<String> saved = new ArrayList<>();
        private final Map<String, Double> metrics = new LinkedHashMap<>();

        /** @param storage {@code null} if the program is only checked */
        private Engine(StepStorage storage, BooleanSupplier stopped) {
            this.storage = storage;
            this.stopped = stopped;
        }

        @Override
        public OperationDescriptor operation(String word) {
            if (operations == null) { // only while a program is checked
                operations = new HashMap<>();
                merLabCore.listRpnOperations().forEach(operation -> operations.put(operation.token(), operation));
            }
            return operations.get(word);
        }

        @Override
        public List<StackElement> calculate(List<String> words, Map<String, StackElement> values) {
            if (storage == null && words.contains("save")) {
                throw new ConflictException("save works in a program itself, not in a function that is used as an operation");
            }
            Supplier<RpnResult> calculation = () -> merLabCore.evaluate(words, List.of(), values,
                    signal -> storage.save(signal, null));
            RpnResult result = words.contains("save") ? storage.together(calculation) : calculation.get();
            saved.addAll(result.saved());
            return result.stack();
        }

        @Override
        public void checkModel(String model) {
            if (MODEL.matcher(model).matches()) {
                return; // whether the user has it is only known when it runs
            }
            CatalogEntry algorithm;
            try {
                algorithm = mlCore.algorithm(model);
            } catch (NotFoundException e) {
                throw invalid(CODE, "there is no algorithm " + model + "; write one of GET /ml/algorithms, or model:4");
            }
            if (algorithm.kind() != CatalogEntry.Kind.ALGORITHM || !algorithm.executable()) {
                throw invalid(CODE, algorithm.name() + " cannot run in a program; GET /ml/algorithms lists what can");
            }
        }

        @Override
        public void checkCalls(String model, List<Call> calls) {
            if (MODEL.matcher(model).matches()) {
                if (calls.size() != 1 || !calls.get(0).action().equals(PREDICT)
                        || !calls.get(0).arguments().keySet().equals(Set.of(INPUTS))) {
                    throw invalid(CODE, "a saved model only has " + PREDICT + "(" + INPUTS + ": ...)");
                }
                return;
            }
            AlgorithmShape shape = mlCore.shape(model).orElse(null);
            if (shape == null) {
                return; // checkModel has told it
            }
            for (int i = 0; i < calls.size(); i++) {
                Call call = calls.get(i);
                if (i == calls.size() - 1 && isRead(shape, call)) {
                    if (!call.arguments().keySet().equals(Set.of(PipelineValidator.OUTPUT))) {
                        throw invalid(CODE, READ + " needs output: \"state.labels\", for example");
                    }
                } else {
                    check(i == 0 && isCreation(shape, call) ? creations(shape, call) : shape.actions(), call);
                }
            }
        }

        private static void check(List<AlgorithmShape.Call> possible, Call call) {
            List<AlgorithmShape.Call> same = possible.stream().filter(one -> one.name().equals(call.action())).toList();
            if (same.isEmpty() && !CONSTRUCTOR.equals(call.action())) {
                throw invalid(CODE, "there is no action " + call.action() + "; possible: "
                        + possible.stream().map(AlgorithmShape.Call::name).distinct().collect(Collectors.joining(", ")));
            }
            if (!same.isEmpty() && same.stream().noneMatch(one -> names(one).containsAll(call.arguments().keySet()))) {
                throw invalid(CODE, call.action() + " takes " + same.stream().map(one -> "(" + String.join(", ", names(one))
                        + ")").collect(Collectors.joining(" or ")));
            }
        }

        private static List<String> names(AlgorithmShape.Call call) {
            return call.inputs().stream().map(AlgorithmShape.Input::name).toList();
        }

        private static List<AlgorithmShape.Call> creations(AlgorithmShape shape, Call call) {
            return shape.create().stream().filter(one -> one.name().equals(call.action())).toList();
        }

        private static boolean isAction(AlgorithmShape shape, Call call) {
            return shape.actions().stream().anyMatch(one -> one.name().equals(call.action()));
        }

        private static boolean isCreation(AlgorithmShape shape, Call call) {
            return !isAction(shape, call) && (CONSTRUCTOR.equals(call.action()) || !creations(shape, call).isEmpty());
        }

        private static boolean isRead(AlgorithmShape shape, Call call) {
            return READ.equals(call.action()) && !isAction(shape, call);
        }

        @Override
        public StackElement runModel(String model, List<Call> calls) {
            Matcher stored = MODEL.matcher(model);
            if (stored.matches()) {
                return storage.predict(Long.parseLong(stored.group(1)), toElement(calls.get(0).arguments().get(INPUTS)));
            }
            AlgorithmShape shape = mlCore.shape(model).orElseThrow();
            Call last = calls.get(calls.size() - 1);
            String output = isRead(shape, last) ? String.valueOf(last.arguments().get(PipelineValidator.OUTPUT)) : null;
            List<Call> actions = output == null ? calls : calls.subList(0, calls.size() - 1);
            Call creation = !actions.isEmpty() && isCreation(shape, actions.get(0)) ? actions.get(0) : null;
            AlgorithmOutcome outcome = mlCore.runAlgorithm(new AlgorithmRun(model,
                    creation == null ? null : creation.action(), creation == null ? null : creation.arguments(),
                    actions.stream().skip(creation == null ? 0 : 1)
                            .map(call -> AlgorithmRun.Action.of(call.action(), call.arguments())).toList()));
            metrics.putAll(StepValues.metrics(outcome));
            if (!outcome.toSave().isEmpty()) {
                saved.addAll(storage.together(() -> outcome.toSave().stream().map(signal -> storage.save(signal, null))
                        .toList()));
            }
            StackElement result = StepValues.output(outcome, output);
            if (result == null) {
                throw invalid(CODE, model + " gives no value back; end with ." + READ + "(output: \"state...\"); state has "
                        + outcome.state().keySet());
            }
            return result;
        }

        private static StackElement toElement(Object value) {
            return value instanceof Map<?, ?> ? new StackElement(ElementType.DATASET, null, value, null)
                    : StepValues.toElement(INPUTS, value);
        }

        @Override
        public boolean isStopped() {
            return stopped.getAsBoolean();
        }
    }
}
