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
package com.merlab.stackflow.scenario;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.pipeline.PipelineValidator;
import com.merlab.stackflow.pipeline.ProgramCheck;
import com.merlab.stackflow.pipeline.ProgramToRun;
import com.merlab.stackflow.pipeline.SavedPipeline;
import com.merlab.stackflow.scenario.UseCaseStep.Kind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Whether the steps of a use case are correct, and what they still need (GSM10.2, DA-016). Whether the user sees a scenario
 * or a project is the question of {@link UseCaseServiceBean}.
 */
class UseCaseCheck {

    private final PipelineValidator validator;
    private final PipelineExecutor executor;

    UseCaseCheck(PipelineValidator validator, PipelineExecutor executor) {
        this.validator = validator;
        this.executor = executor;
    }

    /** @throws ValidationFailedException (400) with one detail for each problem, such as {@code steps[2].input} */
    void validate(UseCaseContent content) {
        executor.validate(request(content.config()));
        List<ErrorDetail> problems = new ArrayList<>();
        Map<String, Kind> before = new HashMap<>();
        for (int i = 0; i < content.steps().size(); i++) {
            UseCaseStep step = content.steps().get(i);
            String at = at(i);
            for (ErrorDetail problem : problems(step, before)) {
                problems.add(new ErrorDetail(at + problem.field(), problem.message()));
            }
            if (before.putIfAbsent(step.name(), step.kind()) != null) {
                problems.add(new ErrorDetail(at + "name", "another step is called " + step.name()));
            }
        }
        if (content.output() != null && !before.containsKey(content.output())) {
            problems.add(new ErrorDetail("output", "there is no step " + content.output()));
        }
        if (!problems.isEmpty()) {
            throw new ValidationFailedException("Request is invalid", problems);
        }
    }

    static String at(int step) {
        return "steps[" + step + "].";
    }

    private List<ErrorDetail> problems(UseCaseStep step, Map<String, Kind> before) {
        List<ErrorDetail> problems = new ArrayList<>();
        boolean stored = step.kind() == Kind.SCENARIO || step.kind() == Kind.PROJECT;
        if (stored && step.id() == null) {
            problems.add(new ErrorDetail("id", "a step " + step.kind() + " needs the id of the "
                    + (step.kind() == Kind.SCENARIO ? "scenario" : "project")));
        }
        if (!stored) {
            refuse(step.id() != null, "id", step, problems);
        }
        refuse(step.kind() != Kind.PROJECT && step.pipelineVersion() != null, "pipelineVersion", step, problems);
        refuse(stored && !step.params().isEmpty(), "params", step, problems);
        refuse((stored || step.kind() == Kind.COMPARE) && step.operation() != null, "operation", step, problems);

        if (step.kind() == Kind.SCENARIO && !step.input().isEmpty()) {
            problems.add(new ErrorDetail("input", "a scenario always runs with its own data; use a step PROJECT"));
        } else {
            checkInput(step, before, problems);
        }
        if (step.kind() == Kind.COMPARE) {
            checkComparison(step, problems);
        } else if (!stored) {
            checkOperation(step, problems);
        }
        return problems;
    }

    private static void refuse(boolean wrong, String field, UseCaseStep step, List<ErrorDetail> problems) {
        if (wrong) {
            problems.add(new ErrorDetail(field, "a step " + step.kind() + " has no " + field));
        }
    }

    private static void checkInput(UseCaseStep step, Map<String, Kind> before, List<ErrorDetail> problems) {
        for (String name : step.input()) {
            if (!before.containsKey(name)) {
                problems.add(new ErrorDetail("input", "there is no earlier step " + name));
            } else if (before.get(name) == Kind.COMPARE) {
                problems.add(new ErrorDetail("input", name + " is a comparison; it gives nothing to calculate with"));
            }
        }
    }

    private static void checkComparison(UseCaseStep step, List<ErrorDetail> problems) {
        if (step.input().size() != 2) {
            problems.add(new ErrorDetail("input", "a comparison needs the names of exactly two earlier steps"));
        }
        for (Map.Entry<String, Object> param : step.params().entrySet()) {
            if (!UseCaseStep.TOLERANCE.equals(param.getKey())) {
                problems.add(new ErrorDetail("params." + param.getKey(), "unknown; a comparison only has "
                        + UseCaseStep.TOLERANCE));
            } else if (!(param.getValue() instanceof Number number) || !(number.doubleValue() >= 0)
                    || Double.isInfinite(number.doubleValue())) {
                problems.add(new ErrorDetail("params." + param.getKey(), "must be a number, 0 or more"));
            }
        }
    }

    private void checkOperation(UseCaseStep step, List<ErrorDetail> problems) {
        if (step.operation() == null) {
            problems.add(new ErrorDetail("operation", "a step " + step.kind() + " needs an operation"));
            return;
        }
        try {
            validator.check(program(step));
        } catch (ValidationFailedException e) {
            e.details().forEach(detail -> problems.add(new ErrorDetail(detail.field().substring(at(0).length()),
                    detail.message())));
        }
    }

    /** The step as a program with one step. */
    private static PipelineDefinition program(UseCaseStep step) {
        return new PipelineDefinition(List.of(new PipelineStep(StepKind.valueOf(step.kind().name()), step.operation(),
                step.params())));
    }

    private static PipelineRunRequest request(Map<String, Object> config) {
        return new PipelineRunRequest(0, null, List.of(), config, List.of());
    }

    /**
     * What a step of its own still needs: {@code config.k} for a value of the use case, {@code steps[1].input} for data.
     */
    Set<String> missing(int index, UseCaseStep step, Map<String, Object> config, String username, boolean admin) {
        if (step.kind() == Kind.COMPARE) {
            return Set.of();
        }
        return missing(step, config, username, admin, at(index), new ProgramToRun(
                new SavedPipeline(0, null, false, program(step), null, null), username, Set.of()));
    }

    /** As {@link #missing(int, UseCaseStep, Map, String, boolean)}, for a step that runs the pipeline of a project. */
    Set<String> missing(int index, UseCaseStep step, Map<String, Object> config, String username, boolean admin,
            ProgramToRun toRun) {
        return missing(step, config, username, admin, at(index) + "project.", toRun);
    }

    private Set<String> missing(UseCaseStep step, Map<String, Object> config, String username, boolean admin, String at,
            ProgramToRun toRun) {
        Set<String> missing = new LinkedHashSet<>();
        for (ErrorDetail detail : executor.missing(username, admin, toRun, request(config))) {
            String field = detail.field();
            if (field.startsWith(ProgramCheck.CONFIG)) {
                missing.add(field);
            } else if (!ProgramCheck.DATA.equals(field)) {
                missing.add(at + field);
            } else if (step.input().isEmpty()) { // how much an earlier step gives is only known when it has run
                missing.add(at.substring(0, at.indexOf('.') + 1) + "input");
            }
        }
        return missing;
    }
}
