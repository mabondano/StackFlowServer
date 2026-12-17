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

import com.merlab.stackflow.application.ml.AlgorithmJobHandler;
import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.domain.error.AlgorithmNotExecutableException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.pipeline.ConfigNames;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Checks a program before it is saved (GSM2.1, DISENO_GSM §2): every operation and every algorithm exists and is written
 * correctly. It does not calculate, and it does not look for stored data. Plain Java.
 *
 * <p>A word of an RPN step that is no operation is a name of the configuration. Whether the configuration has it is only
 * known when the program runs.</p>
 */
public class PipelineValidator {

    /** Field of {@code params} that says which result of an algorithm goes on the stack. */
    public static final String OUTPUT = "output";

    private static final Pattern LOAD = Pattern.compile("(signal|dataset|file):[1-9][0-9]{0,18}");
    private static final Pattern SAVE = Pattern.compile("(signal|dataset)(:.*)?");
    private static final String STACK = "stack";
    private static final Set<String> STACK_PARTS = Set.of(STACK, STACK + ".inputs", STACK + ".targets");

    /** {@link AlgorithmShape.Call#name()} of a constructor. */
    private static final String CONSTRUCTOR = "new";

    private final ProgramWords words;
    private final MLCoreService mlCore;
    private final MerlynixSteps merlynix;

    /** @param operations every operation of the stack; asked each time, because plugins come and go (L1.4) */
    public PipelineValidator(Supplier<List<OperationDescriptor>> operations, MLCoreService mlCore,
            MerlynixSteps merlynix) {
        this.merlynix = merlynix;
        this.words = new ProgramWords(operations);
        this.mlCore = mlCore;
    }

    /** @throws ValidationFailedException (400) with one detail per wrong step, such as {@code steps[2].operation} */
    public void check(PipelineDefinition program) {
        List<ErrorDetail> problems = new ArrayList<>();
        for (int i = 0; i < program.steps().size(); i++) {
            try {
                check(program.steps().get(i));
            } catch (ValidationFailedException e) {
                String at = "steps[" + i + "].";
                e.details().forEach(detail -> problems.add(new ErrorDetail(at + detail.field(), detail.message())));
            }
        }
        if (!problems.isEmpty()) {
            throw new ValidationFailedException("Request is invalid", problems);
        }
    }

    /** Whether it looks like {@code signal:12}, {@code dataset:3} or {@code file:7}. */
    static boolean isStoredData(String ref) {
        return LOAD.matcher(ref).matches();
    }

    private void check(PipelineStep step) {
        switch (step.kind()) {
            case LOAD -> {
                matches(step, LOAD, "is not stored data; write signal:12, dataset:3 or file:7");
                noParams(step);
            }
            case SAVE -> {
                matches(step, SAVE, "is no place to store; write signal:<name> or dataset:<name>");
                noParams(step);
            }
            case RPN -> checkExpression(step);
            case ALGORITHM -> checkAlgorithm(step);
            case MERLYNIX -> merlynix.read(step);
        }
    }

    private static void matches(PipelineStep step, Pattern pattern, String otherwise) {
        if (!pattern.matcher(step.operation()).matches()) {
            throw invalid("operation", step.operation() + " " + otherwise);
        }
    }

    private static void noParams(PipelineStep step) {
        if (!step.params().isEmpty()) {
            throw invalid("params", "a step " + step.kind() + " has no options");
        }
    }

    private void checkExpression(PipelineStep step) {
        List<String> tokens = ProgramWords.tokens(step);
        for (String token : tokens) {
            if (!words.isOperation(token) && !words.isReserved(token) && !ConfigNames.isName(token) && !isText(token)
                    && !isNumber(token)) {
                throw invalid("operation", "there is no operation " + token);
            }
        }
        if (!step.params().isEmpty() && (tokens.size() != 1 || !words.isOperation(tokens.get(0)))) {
            throw invalid("params", "only a single operation has options, not an expression");
        }
    }

    private static boolean isText(String token) {
        return token.startsWith("\"") || token.startsWith("'");
    }

    private static boolean isNumber(String token) {
        try {
            Double.parseDouble(token);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** Also for the recipe of a model (H2.2). */
    void checkAlgorithm(PipelineStep step) {
        CatalogEntry algorithm;
        try {
            algorithm = mlCore.algorithm(step.operation());
        } catch (NotFoundException e) {
            throw invalid("operation", "there is no algorithm " + step.operation());
        }
        if (algorithm.kind() != CatalogEntry.Kind.ALGORITHM || !algorithm.executable()) {
            throw invalid("operation", algorithm.name() + " cannot run in a program; GET /ml/algorithms lists what can");
        }
        Object output = step.params().get(OUTPUT);
        if (step.params().containsKey(OUTPUT) && !(output instanceof String text && !text.isBlank())) {
            throw invalid("params." + OUTPUT, "must be a text such as state.labels");
        }
        boolean open = hasPlaceholders(step.params(), "params");
        try {
            AlgorithmRun run = toRun(step);
            if (open) {
                checkNames(run);
            } else {
                mlCore.checkAlgorithm(run); // every value is known already
            }
        } catch (AlgorithmNotExecutableException e) {
            throw invalid("operation", e.getMessage());
        } catch (ValidationFailedException e) {
            throw new ValidationFailedException(e.getMessage(), e.details().stream()
                    .map(detail -> new ErrorDetail(field(detail.field()), detail.message())).toList());
        }
    }

    /** The step as a run of {@code /ml/algorithms}, with the placeholders still in it. */
    static AlgorithmRun toRun(PipelineStep step) {
        Map<String, Object> payload = new HashMap<>(step.params());
        payload.remove(OUTPUT);
        if (payload.containsKey(AlgorithmJobHandler.ALGORITHM)) {
            throw invalid("payload." + AlgorithmJobHandler.ALGORITHM, "unknown field");
        }
        payload.put(AlgorithmJobHandler.ALGORITHM, step.operation());
        return AlgorithmJobHandler.toRun(payload);
    }

    /** The job speaks of its payload; here it is the field {@code params} of the step. */
    private static String field(String field) {
        return "params." + (field.startsWith("payload.") ? field.substring("payload.".length()) : field);
    }

    private void checkNames(AlgorithmRun run) {
        AlgorithmShape shape = mlCore.shape(run.algorithm()).orElseThrow();
        if (run.create() != null && !CONSTRUCTOR.equals(run.create()) && !has(shape.create(), run.create())) {
            throw invalid(AlgorithmJobHandler.CREATE, "there is no " + run.create() + "; possible: "
                    + names(shape.create()));
        }
        for (int i = 0; i < run.actions().size(); i++) {
            String name = run.actions().get(i).name();
            if (!has(shape.actions(), name)) {
                throw invalid(AlgorithmJobHandler.ACTIONS + "[" + i + "]." + AlgorithmJobHandler.NAME,
                        "there is no action " + name + "; possible: " + names(shape.actions()));
            }
        }
    }

    private static boolean has(List<AlgorithmShape.Call> calls, String name) {
        return calls.stream().anyMatch(call -> call.name().equals(name));
    }

    private static String names(List<AlgorithmShape.Call> calls) {
        return calls.stream().map(AlgorithmShape.Call::name).distinct().collect(Collectors.joining(", "));
    }

    /** Whether some value only gets known when the program runs. */
    private static boolean hasPlaceholders(Object value, String at) {
        if (value instanceof Map<?, ?> map) {
            boolean found = false;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                found |= hasPlaceholders(entry.getValue(), at + "." + entry.getKey());
            }
            return found;
        }
        if (value instanceof List<?> list) {
            boolean found = false;
            for (int i = 0; i < list.size(); i++) {
                found |= hasPlaceholders(list.get(i), at + "[" + i + "]");
            }
            return found;
        }
        String name = ConfigNames.placeholder(value);
        if (name == null) {
            return false;
        }
        if (name.contains(".") && !STACK_PARTS.contains(name)) {
            throw invalid(at, "$" + name + " is unknown; only $stack has parts: $stack.inputs and $stack.targets");
        }
        return true;
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
