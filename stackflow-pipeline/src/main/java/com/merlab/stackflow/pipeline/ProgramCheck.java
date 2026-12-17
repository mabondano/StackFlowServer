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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.merlynix.ProgramParam;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.pipeline.ConfigNames;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.ports.MerlynixProgram;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * What a program still needs before it can run (GSM3.2, DISENO_GSM §4). It looks at the program only; whether the data
 * exists is somebody else's question. Plain Java.
 */
public class ProgramCheck {

    public static final String STEPS = "steps";
    public static final String DATA = "data";

    /** Before the name of a missing value, such as {@code config.cutoff}. */
    public static final String CONFIG = "config.";

    private final ProgramWords words;
    private final MerlynixSteps merlynix;

    /** @param operations every operation of the stack; asked each time, because plugins come and go (L1.4) */
    public ProgramCheck(Supplier<List<OperationDescriptor>> operations, MerlynixSteps merlynix) {
        this.merlynix = merlynix;
        this.words = new ProgramWords(operations);
    }

    /** @throws ValidationFailedException (400) if a name or a value cannot be in a configuration */
    public void checkConfig(Map<String, Object> config) {
        List<ErrorDetail> problems = new ArrayList<>();
        config.forEach((name, value) -> {
            if (words.isOperation(name) || words.isReserved(name)) {
                problems.add(new ErrorDetail(CONFIG + name, name + " already means something in an expression; choose "
                        + "another name"));
            } else if (!ConfigNames.isName(name)) {
                problems.add(new ErrorDetail(CONFIG + name, "a name has letters, digits and _, starts with a letter and "
                        + "is not stack"));
            } else if (!isPlain(value)) {
                problems.add(new ErrorDetail(CONFIG + name, "must be a number, a text, true, false or a list of them"));
            }
        });
        if (!problems.isEmpty()) {
            throw new ValidationFailedException("Request is invalid", problems);
        }
    }

    private static boolean isPlain(Object value) {
        return value instanceof Number || value instanceof String || value instanceof Boolean
                || value instanceof Collection<?> list && list.stream().allMatch(ProgramCheck::isPlain);
    }

    /**
     * @param config  names the configuration has
     * @param onStack how many elements lie on the stack at the beginning
     * @return what is missing, such as {@code steps}, {@code config.cutoff} or {@code data}; empty if it can run. That does
     *         not promise that the calculation works.
     */
    public List<String> missing(PipelineDefinition program, Set<String> config, int onStack) {
        if (program.steps().isEmpty()) {
            return List.of(STEPS);
        }
        Set<String> missing = new LinkedHashSet<>();
        for (PipelineStep step : program.steps()) {
            for (String name : names(step)) {
                if (!config.contains(name)) {
                    missing.add(CONFIG + name);
                }
            }
        }
        if (needsData(program, onStack)) {
            missing.add(DATA);
        }
        return List.copyOf(missing);
    }

    private Set<String> names(PipelineStep step) {
        Set<String> names = new LinkedHashSet<>();
        if (step.kind() == StepKind.RPN) {
            ProgramWords.tokens(step).stream().filter(words::isConfigName).forEach(names::add);
        } else if (step.kind() == StepKind.ALGORITHM) {
            addNames(step.params(), names);
        } else if (step.kind() == StepKind.MERLYNIX && read(step) != null) {
            read(step).params().stream().filter(ProgramParam::required).map(ProgramParam::name).forEach(names::add);
        }
        return names;
    }

    /** @return {@code null} if the program is wrong now, perhaps without a plugin: the run says why */
    private MerlynixProgram read(PipelineStep step) {
        try {
            return merlynix.read(step);
        } catch (ValidationFailedException e) {
            return null;
        }
    }

    private static void addNames(Object value, Set<String> names) {
        if (value instanceof Map<?, ?> map) {
            map.values().forEach(one -> addNames(one, names));
        } else if (value instanceof Collection<?> list) {
            list.forEach(one -> addNames(one, names));
        } else if (ConfigNames.placeholder(value) != null && !StepValues.usesStack(value)) {
            names.add(ConfigNames.placeholder(value));
        }
    }

    /** Counts what lies on the stack until the first operation; what comes later depends on the results. */
    private boolean needsData(PipelineDefinition program, int onStack) {
        int there = onStack;
        for (PipelineStep step : program.steps()) {
            switch (step.kind()) {
                case LOAD -> there++;
                case SAVE -> {
                    if (there == 0) {
                        return true;
                    }
                }
                case MERLYNIX -> {
                    MerlynixProgram merlynixProgram = read(step);
                    return merlynixProgram != null && there < merlynixProgram.inputs().size();
                }
                case ALGORITHM -> {
                    return there == 0 && StepValues.usesStack(step.params());
                }
                case RPN -> {
                    for (String token : ProgramWords.tokens(step)) {
                        if (words.isOperation(token)) {
                            return there < words.arity(token);
                        }
                        there += "pad".equals(token) ? 0 : 1;
                    }
                }
            }
        }
        return false;
    }
}
