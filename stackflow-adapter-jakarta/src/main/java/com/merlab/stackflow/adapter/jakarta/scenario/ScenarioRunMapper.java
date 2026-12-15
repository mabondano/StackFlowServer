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
package com.merlab.stackflow.adapter.jakarta.scenario;

import com.merlab.stackflow.adapter.jakarta.job.JobMapper;
import com.merlab.stackflow.adapter.jakarta.pipeline.PipelineMapper;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.pipeline.RunDataDTO;
import com.merlab.stackflow.contract.scenario.ScenarioBatchRunDTO;
import com.merlab.stackflow.contract.scenario.ScenarioCompareDTO;
import com.merlab.stackflow.contract.scenario.ScenarioDifferenceDTO;
import com.merlab.stackflow.contract.scenario.ScenarioRunDTO;
import com.merlab.stackflow.contract.scenario.ScenarioRunRequestDTO;
import com.merlab.stackflow.contract.scenario.ScenarioSkippedDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.scenario.Comparison;
import com.merlab.stackflow.scenario.Revision;
import com.merlab.stackflow.scenario.SavedRun;
import com.merlab.stackflow.scenario.ScenarioRunService.Batch;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** The runs of {@code /scenarios} (GSM6.3). Pure Java (R8). */
public final class ScenarioRunMapper {

    private ScenarioRunMapper() {
    }

    /** @param revision already validated; {@code null} means {@code FIXED} */
    public static Revision toRevision(String revision) {
        return Revision.valueOf(new ScenarioRunRequestDTO(revision).revisionOrDefault());
    }

    public static ScenarioBatchRunDTO toDTO(JobDTO job, Batch batch) {
        return new ScenarioBatchRunDTO(job, batch.accepted(), batch.skipped().stream()
                .map(skipped -> new ScenarioSkippedDTO(skipped.scenarioId(), skipped.state().name(),
                        skipped.missing().stream().map(ErrorDetail::field).toList()))
                .toList());
    }

    public static ScenarioRunDTO toDTO(SavedRun run) {
        return new ScenarioRunDTO(run.id(), run.scenarioId(), run.jobId(), run.status(), run.userId(), run.projectId(),
                run.pipelineVersion(), run.revision(), run.steps().stream().map(PipelineMapper::toDTO).toList(),
                run.config(), run.data().stream().map(used -> new RunDataDTO(used.ref(), used.sha256())).toList(),
                run.outputs() == null ? null : run.outputs().stream().map(ScenarioRunMapper::toElement).toList(),
                run.metrics(), run.errorCode() == null ? null
                        : JobMapper.toErrorDTO(run.errorCode(), run.errorMessage(), null),
                text(run.startedAt()), text(run.finishedAt()));
    }

    /** As it was stored: a value such as NaN is a text in JSON, and stays one. */
    @SuppressWarnings("unchecked") // JSON objects have texts as names
    private static StackElementDTO toElement(Map<String, Object> element) {
        return new StackElementDTO((String) element.get("type"), (String) element.get("ref"), element.get("value"),
                (Map<String, Object>) element.get("meta"));
    }

    public static ScenarioCompareDTO toDTO(Comparison comparison) {
        return new ScenarioCompareDTO(comparison.runA(), comparison.runB(), comparison.equal(),
                comparison.differenceCount(), comparison.differences().stream()
                        .map(one -> new ScenarioDifferenceDTO(one.path(), one.a(), one.b(), one.delta())).toList(),
                comparison.changed(), comparison.tolerance());
    }

    private static String text(Instant time) {
        return time == null ? null : time.toString();
    }

    public static List<ScenarioRunDTO> toDTOs(List<SavedRun> runs) {
        return runs.stream().map(ScenarioRunMapper::toDTO).toList();
    }
}
