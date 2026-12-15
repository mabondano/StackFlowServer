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
package com.merlab.stackflow.adapter.jakarta.usecase;

import com.merlab.stackflow.adapter.jakarta.job.JobMapper;
import com.merlab.stackflow.adapter.jakarta.scenario.ScenarioRunMapper;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.scenario.ScenarioDifferenceDTO;
import com.merlab.stackflow.contract.usecase.UseCaseComparisonDTO;
import com.merlab.stackflow.contract.usecase.UseCaseRunDTO;
import com.merlab.stackflow.contract.usecase.UseCaseRunStepDTO;
import com.merlab.stackflow.scenario.SavedUseCaseRun;
import com.merlab.stackflow.scenario.SavedUseCaseRun.Step;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** The runs of {@code /usecases} (GSM11.4). Pure Java (R8). */
public final class UseCaseRunMapper {

    private UseCaseRunMapper() {
    }

    /** With everything that came out. */
    public static UseCaseRunDTO toDTO(SavedUseCaseRun run) {
        return toDTO(run, true);
    }

    /** Without the outputs of the steps, which may be large. */
    public static UseCaseRunDTO toListItem(SavedUseCaseRun run) {
        return toDTO(run, false);
    }

    private static UseCaseRunDTO toDTO(SavedUseCaseRun run, boolean withOutputs) {
        return new UseCaseRunDTO(run.id(), run.useCaseId(), run.jobId(), run.status(), run.userId(), run.config(),
                run.steps().stream().map(step -> toDTO(step, withOutputs)).toList(), run.output(),
                error(run.errorCode(), run.errorMessage()), text(run.startedAt()), text(run.finishedAt()));
    }

    private static UseCaseRunStepDTO toDTO(Step step, boolean withOutputs) {
        return new UseCaseRunStepDTO(UseCaseMapper.toDTO(step.step()), step.status(), step.scenarioRunId(),
                step.outputs() == null || !withOutputs ? null
                        : step.outputs().stream().map(ScenarioRunMapper::toElement).toList(),
                step.metrics(), step.saved(), step.comparison() == null ? null : toComparison(step.comparison()),
                error(step.errorCode(), step.errorMessage()), text(step.startedAt()), text(step.finishedAt()));
    }

    /** From the JSON that the server has stored. */
    @SuppressWarnings("unchecked")
    private static UseCaseComparisonDTO toComparison(Map<String, Object> comparison) {
        return new UseCaseComparisonDTO((Boolean) comparison.get("equal"),
                ((Number) comparison.get("differenceCount")).intValue(),
                ((List<Map<String, Object>>) comparison.get("differences")).stream().map(one -> new ScenarioDifferenceDTO(
                        (String) one.get("path"), one.get("a"), one.get("b"),
                        one.get("delta") == null ? null : ((Number) one.get("delta")).doubleValue())).toList(),
                ((Number) comparison.get("tolerance")).doubleValue());
    }

    private static ErrorDTO error(String code, String message) {
        return code == null ? null : JobMapper.toErrorDTO(code, message, null);
    }

    private static String text(Instant time) {
        return time == null ? null : time.toString();
    }
}
