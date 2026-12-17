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
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Refuses what is known to give something else in parts (G3.2, decided by the user on 15.12.2026). Without
 * {@code batch} everything runs as always. Plain Java.
 */
final class BatchCheck {

    private static final Map<String, String> NOT_IN_PARTS = new HashMap<>();

    static {
        for (String operation : List.of("norm", "fft", "intg", "mean", "var", "std", "median", "min", "max", "range",
                "acor", "zcr", "skew", "kurt", "lqr", "last")) {
            NOT_IN_PARTS.put(operation, "needs the whole signal");
        }
        for (String operation : List.of("dec", "ip", "conv", "convR", "convRS")) {
            NOT_IN_PARTS.put(operation, "gives a signal of another length");
        }
        for (String operation : List.of("gsin", "gsinall", "gnorm", "gnormall")) {
            NOT_IN_PARTS.put(operation, "would start again in every part");
        }
        NOT_IN_PARTS.put("save", "would store every part; use a step SAVE at the end");
    }

    private BatchCheck() {
    }

    /** @throws ValidationFailedException (400) with one detail for each problem, such as {@code steps[1].operation} */
    static void check(PipelineDefinition program) {
        List<ErrorDetail> problems = new ArrayList<>();
        List<PipelineStep> steps = program.steps();
        int body = body(program);
        for (int i = 0; i < body; i++) {
            PipelineStep step = steps.get(i);
            String at = "steps[" + i + "].";
            if (step.kind() == StepKind.SAVE) {
                problems.add(new ErrorDetail(at + "kind", "with batch, SAVE is only possible at the end"));
            } else if (step.kind() == StepKind.ALGORITHM) {
                problems.add(new ErrorDetail(at + "kind", "with batch, an algorithm would learn from each part alone"));
            } else if (step.kind() == StepKind.MERLYNIX) {
                problems.add(new ErrorDetail(at + "kind", "with batch, a program would see each part alone"));
            } else if (step.kind() == StepKind.RPN) {
                ProgramWords.tokens(step).stream().distinct().filter(NOT_IN_PARTS::containsKey).forEach(token -> problems
                        .add(new ErrorDetail(at + "operation", token + " " + NOT_IN_PARTS.get(token))));
            }
        }
        if (!problems.isEmpty()) {
            throw new ValidationFailedException("This pipeline cannot run in parts: " + problems.get(0).field() + " "
                    + problems.get(0).message(), problems);
        }
    }

    /** How many steps there are before the {@code SAVE} steps at the end. */
    static int body(PipelineDefinition program) {
        int end = program.steps().size();
        while (end > 0 && program.steps().get(end - 1).kind() == StepKind.SAVE) {
            end--;
        }
        return end;
    }
}
