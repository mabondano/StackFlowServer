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
package com.merlab.stackflow.adapter.jakarta.pipeline;

import com.merlab.stackflow.contract.pipeline.PipelineDTO;
import com.merlab.stackflow.contract.pipeline.PipelineStepDTO;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.pipeline.SavedPipeline;

/** {@code /projects/{id}/pipeline} (GSM2.4): {@link PipelineDTO} ↔ domain. Pure Java (R8). */
public final class PipelineMapper {

    private PipelineMapper() {
    }

    public static PipelineDefinition toProgram(PipelineDTO body) {
        return new PipelineDefinition(body.steps().stream()
                .map(step -> new PipelineStep(StepKind.valueOf(step.kind()), step.operation().trim(), step.params()))
                .toList());
    }

    /** A project without a saved pipeline has neither version nor {@code current}. */
    public static PipelineDTO toDTO(SavedPipeline saved) {
        return new PipelineDTO(saved.projectId(), saved.version(), saved.version() == null ? null : saved.current(),
                saved.program().steps().stream().map(PipelineMapper::toDTO).toList(), saved.createdBy(),
                saved.createdAt() == null ? null : saved.createdAt().toString());
    }

    public static PipelineStepDTO toDTO(PipelineStep step) {
        return new PipelineStepDTO(step.kind().name(), step.operation(), step.params().isEmpty() ? null : step.params());
    }
}
