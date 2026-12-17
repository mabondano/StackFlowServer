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
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.merlynix.ProgramAlert;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.MerlynixProgram;
import com.merlab.stackflow.rpn.StackSession;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Runs a program step by step on one stack (GSM3.1, DISENO_GSM §2): the only engine, for the Run button and for the
 * scenarios. MerLabCore calculates; this class only passes the stack from one step to the next. Plain Java.
 *
 * <ul>
 *   <li>{@code LOAD} puts stored data on the stack, and {@code SAVE} stores the top, which stays there.</li>
 *   <li>{@code RPN} calculates on the stack; the names of the configuration are its variables.</li>
 *   <li>{@code ALGORITHM} gets its values from the configuration and from {@code "$stack"}. Its result goes on the stack,
 *       in the place of the element it has used. If it gives no result, the stack stays as it was.</li>
 * </ul>
 *
 * <p>What a step has stored stays, also if a later step fails.</p>
 */
public class PipelineRunner {

    /** The operation that stores a signal. */
    private static final String SAVE = "save";

    private final MerLabCorePort merLabCore;
    private final MLCoreService mlCore;
    private final ProgramWords words;
    private final MerlynixSteps merlynix;

    /** @param merlynix {@code null} where a program never has such a step */
    public PipelineRunner(MerLabCorePort merLabCore, MLCoreService mlCore, MerlynixSteps merlynix) {
        this.merlynix = merlynix;
        this.merLabCore = merLabCore;
        this.mlCore = mlCore;
        this.words = new ProgramWords(merLabCore::listRpnOperations);
    }

    /**
     * @param stack  its data is already there; the result is in it at the end
     * @param config named values for the program
     * @throws StepFailedException if a step cannot be done; its code is the one of the cause
     */
    public PipelineOutcome run(PipelineDefinition program, StackSession stack, Map<String, Object> config,
            StepStorage storage, StepListener listener) {
        Map<String, Double> metrics = new LinkedHashMap<>();
        List<String> saved = new ArrayList<>();
        List<ProgramAlert> alerts = new ArrayList<>();
        for (int i = 0; i < program.steps().size() && !listener.isStopped(); i++) {
            PipelineStep step = program.steps().get(i);
            listener.started(i, step);
            List<String> now;
            try {
                if (step.kind() == StepKind.MERLYNIX) {
                    MerlynixSteps.Done done = program(step, stack, config, storage, listener);
                    metrics.putAll(done.metrics());
                    alerts.addAll(done.result().alerts());
                    for (ProgramAlert alert : done.result().alerts()) {
                        listener.alert(i, alert);
                    }
                    now = done.saved();
                } else {
                    now = run(step, stack, config, storage, metrics);
                }
            } catch (StackflowException e) {
                listener.failed(i, step, StepFailedException.reason(e));
                throw new StepFailedException(i, step, e);
            } catch (RuntimeException | Error e) {
                listener.failed(i, step, "unexpected error");
                throw e;
            }
            saved.addAll(now);
            listener.completed(i, step, stack.snapshot(), now);
        }
        return new PipelineOutcome(stack.snapshot(), metrics, saved, alerts);
    }

    /** The inputs of the program leave the stack; what it gives takes their place. */
    private MerlynixSteps.Done program(PipelineStep step, StackSession stack, Map<String, Object> config,
            StepStorage storage, StepListener listener) {
        MerlynixProgram program = merlynix.read(step);
        List<StackElement> all = stack.snapshot();
        int rest = all.size() - program.inputs().size();
        if (rest < 0) {
            throw new ConflictException(program.name() + " needs " + program.inputs() + ", and the stack has "
                    + all.size() + " elements");
        }
        MerlynixSteps.Done done = merlynix.run(program, all.subList(rest, all.size()), config, storage,
                listener::isStopped);
        if (!listener.isStopped()) {
            List<StackElement> next = new ArrayList<>(all.subList(0, rest));
            next.addAll(done.result().output());
            stack.replace(next);
        }
        return done;
    }

    /** @return what the step has stored */
    private List<String> run(PipelineStep step, StackSession stack, Map<String, Object> config, StepStorage storage,
            Map<String, Double> metrics) {
        return switch (step.kind()) {
            case LOAD -> {
                stack.push(List.of(storage.load(step.operation())));
                yield List.of();
            }
            case SAVE -> {
                if (stack.depth() == 0) {
                    throw new ConflictException("there is nothing on the stack to save");
                }
                yield List.of(storage.save(stack.peek(), step.operation()));
            }
            case RPN -> calculate(step, stack, config, storage);
            case ALGORITHM -> algorithm(step, stack, config, storage, metrics);
            case MERLYNIX -> throw new IllegalStateException("program() does it");
        };
    }

    private List<String> calculate(PipelineStep step, StackSession stack, Map<String, Object> config,
            StepStorage storage) {
        List<String> tokens = ProgramWords.tokens(step);
        Supplier<RpnResult> calculation;
        if (step.params().isEmpty()) {
            Map<String, StackElement> variables = variables(tokens, config);
            calculation = () -> merLabCore.evaluate(tokens, stack.snapshot(), variables,
                    signal -> storage.save(signal, null));
        } else {
            calculation = () -> {
                List<String> saved = new ArrayList<>();
                List<StackElement> result = merLabCore.applyRpn(tokens.get(0), stack.snapshot(), step.params(),
                        signal -> {
                            saved.add(storage.save(signal, null));
                            return saved.get(saved.size() - 1);
                        });
                return new RpnResult(result, List.of(), saved);
            };
        }
        RpnResult result = tokens.contains(SAVE) ? storage.together(calculation) : calculation.get();
        stack.replace(result.stack());
        return result.saved();
    }

    private Map<String, StackElement> variables(List<String> tokens, Map<String, Object> config) {
        Map<String, StackElement> variables = new HashMap<>();
        for (String token : tokens) {
            if (words.isConfigName(token)) {
                if (!config.containsKey(token)) {
                    throw new ConflictException("config has no " + token);
                }
                variables.put(token, StepValues.toElement("config." + token, config.get(token)));
            }
        }
        return variables;
    }

    private List<String> algorithm(PipelineStep step, StackSession stack, Map<String, Object> config,
            StepStorage storage, Map<String, Double> metrics) {
        Map<String, Object> params = new LinkedHashMap<>();
        step.params().forEach((name, value) -> params.put(name, PipelineValidator.OUTPUT.equals(name) ? value
                : StepValues.fill(value, config, stack.peek())));
        AlgorithmOutcome outcome = mlCore.runAlgorithm(
                PipelineValidator.toRun(new PipelineStep(step.kind(), step.operation(), params)));
        StackElement result = StepValues.output(outcome, (String) params.get(PipelineValidator.OUTPUT));
        if (result != null) {
            List<StackElement> next = new ArrayList<>(stack.snapshot());
            if (StepValues.usesStack(step.params())) {
                next.remove(next.size() - 1);
            }
            next.add(result);
            stack.replace(next);
        }
        metrics.putAll(StepValues.metrics(outcome));
        return outcome.toSave().isEmpty() ? List.of() : storage.together(
                () -> outcome.toSave().stream().map(signal -> storage.save(signal, null)).toList());
    }
}
