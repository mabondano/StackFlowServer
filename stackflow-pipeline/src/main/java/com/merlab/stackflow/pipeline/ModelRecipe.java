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
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * How to train a model of MerLabCore again, and how to predict with it (H2.2, DA-022). Its values are written as in an
 * {@code ALGORITHM} step: {@code "$stack"} is the training data, and in {@code predict} the input. Plain Java.
 *
 * <p>As a file: {@code {"algorithm":"com.merlab.signals.ml.RandomForestProcessor","params":{…},"actions":[{"name":"train",
 * "data":{…}}],"predict":{"name":"predict","data":{"features":"$stack"}}}}, with the training data inside.</p>
 *
 * @param training {@code create}, {@code params} and {@code actions}
 * @param predict  the action that uses the model
 * @param output   as in an {@code ALGORITHM} step; {@code null} for the value of {@code predict}
 */
record ModelRecipe(String algorithm, Map<String, Object> training, Map<String, Object> predict, String output) {

    /** {@code format} of its file. */
    static final String FORMAT = "recipe";

    static final String PREDICT = "predict";

    private static final Set<String> TRAINING =
            Set.of(AlgorithmJobHandler.CREATE, AlgorithmJobHandler.PARAMS, AlgorithmJobHandler.ACTIONS);

    /** @throws ValidationFailedException if a field has the wrong type or does not exist */
    @SuppressWarnings("unchecked") // JSON objects have texts as names
    static ModelRecipe of(String algorithm, Map<String, Object> params) {
        Map<String, Object> training = new LinkedHashMap<>();
        params.forEach((name, value) -> {
            if (TRAINING.contains(name)) {
                training.put(name, value);
            } else if (!name.equals(PREDICT) && !name.equals(PipelineValidator.OUTPUT)) {
                throw invalid(name, "unknown field");
            }
        });
        if (!(params.get(PREDICT) instanceof Map<?, ?> predict)) {
            throw invalid(PREDICT, "must be an action such as {\"name\":\"predict\",\"data\":{\"features\":\"$stack\"}}");
        }
        Object output = params.get(PipelineValidator.OUTPUT);
        if (output != null && !(output instanceof String)) {
            throw invalid(PipelineValidator.OUTPUT, "must be a text such as state.labels");
        }
        return new ModelRecipe(algorithm, training, (Map<String, Object>) predict, (String) output);
    }

    /** From its file. */
    static ModelRecipe ofFile(Map<String, Object> file) {
        Map<String, Object> params = new LinkedHashMap<>(file);
        if (!(params.remove(AlgorithmJobHandler.ALGORITHM) instanceof String algorithm)) {
            throw invalid(AlgorithmJobHandler.ALGORITHM, "must be a text");
        }
        return of(algorithm, params);
    }

    Map<String, Object> toFile() {
        Map<String, Object> file = new LinkedHashMap<>();
        file.put(AlgorithmJobHandler.ALGORITHM, algorithm);
        file.putAll(training);
        file.put(PREDICT, predict);
        if (output != null) {
            file.put(PipelineValidator.OUTPUT, output);
        }
        return file;
    }

    /** @throws ValidationFailedException if the algorithm cannot do this */
    void check(PipelineValidator validator) {
        if (!StepValues.usesStack(training)) {
            throw invalid(AlgorithmJobHandler.ACTIONS, "must use the training data: \"$stack\", \"$stack.inputs\" or "
                    + "\"$stack.targets\"");
        }
        if (!StepValues.usesStack(predict)) {
            throw invalid(PREDICT + ".data", "must use the input: \"$stack\"");
        }
        validator.checkAlgorithm(new PipelineStep(StepKind.ALGORITHM, algorithm, training));
        try {
            validator.checkAlgorithm(new PipelineStep(StepKind.ALGORITHM, algorithm, use(predict)));
        } catch (ValidationFailedException e) {
            throw new ValidationFailedException(e.getMessage(), e.details().stream().map(detail -> new ErrorDetail(
                    detail.field().replace("params." + AlgorithmJobHandler.ACTIONS + "[0]", "params." + PREDICT),
                    detail.message())).toList());
        }
    }

    /** The same one with the training data inside. */
    @SuppressWarnings("unchecked") // a map stays a map
    ModelRecipe with(StackElement data) {
        return new ModelRecipe(algorithm, (Map<String, Object>) StepValues.fill(training, Map.of(), data), predict, output);
    }

    AlgorithmRun toRun() {
        return PipelineValidator.toRun(new PipelineStep(StepKind.ALGORITHM, algorithm, training));
    }

    @SuppressWarnings("unchecked") // a map stays a map
    List<AlgorithmRun.Action> toPrediction(StackElement input) {
        return PipelineValidator.toRun(new PipelineStep(StepKind.ALGORITHM, algorithm,
                use((Map<String, Object>) StepValues.fill(predict, Map.of(), input)))).actions();
    }

    /** @throws ConflictException if there is none */
    StackElement output(AlgorithmOutcome outcome) {
        StackElement result = StepValues.output(outcome, output);
        if (result == null) {
            throw new ConflictException(predict.get(AlgorithmJobHandler.NAME)
                    + " gives no result; choose one with output, such as state.labels, and train again");
        }
        return result;
    }

    private static Map<String, Object> use(Map<String, Object> action) {
        return Map.of(AlgorithmJobHandler.ACTIONS, List.of(action));
    }

    private static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("params." + field, message)));
    }
}
