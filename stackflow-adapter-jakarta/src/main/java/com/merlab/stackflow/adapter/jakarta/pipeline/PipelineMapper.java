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

import com.merlab.stackflow.adapter.jakarta.stack.StackMapper;
import com.merlab.stackflow.contract.pipeline.BatchConfigDTO;
import com.merlab.stackflow.contract.pipeline.PipelineDTO;
import com.merlab.stackflow.contract.pipeline.PipelineRunRequestDTO;
import com.merlab.stackflow.contract.pipeline.PipelineStepDTO;
import com.merlab.stackflow.contract.pipeline.PipelineTraceDTO;
import com.merlab.stackflow.contract.pipeline.PipelineTraceRequestDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.pipeline.PipelineTrace;
import com.merlab.stackflow.pipeline.SavedPipeline;
import java.util.LinkedHashMap;
import java.util.Map;

/** {@code /projects/{id}/pipeline} (GSM2.4): {@link PipelineDTO} ↔ domain. Pure Java (R8). */
public final class PipelineMapper {

    private PipelineMapper() {
    }

    public static PipelineDefinition toProgram(PipelineDTO body) {
        return new PipelineDefinition(body.steps().stream()
                .map(step -> new PipelineStep(StepKind.valueOf(step.kind()), step.operation().trim(), step.params()))
                .toList());
    }

    /** The steps of a trace. */
    public static PipelineDefinition toProgram(PipelineTraceRequestDTO body) {
        return toProgram(PipelineDTO.request(body.steps()));
    }

    /** What the steps of a trace need. */
    public static PipelineRunRequest toTraceRequest(long projectId, PipelineTraceRequestDTO body) {
        return toRequest(projectId, new PipelineRunRequestDTO(null, body.data(), body.config(), body.stackSnapshot(), null));
    }

    public static PipelineTraceDTO toDTO(PipelineTrace trace) {
        return new PipelineTraceDTO(StackMapper.toDTOs(trace.start()), trace.steps().stream()
                .map(done -> new PipelineTraceDTO.StepDTO(done.index(), done.step().kind().name(), done.step().operation(),
                        done.stack() == null ? null : StackMapper.toDTOs(done.stack()), done.message())).toList());
    }

    /** A project without a saved pipeline has neither version nor {@code current}. */
    public static PipelineDTO toDTO(SavedPipeline saved) {
        return new PipelineDTO(saved.projectId(), saved.version(), saved.version() == null ? null : saved.current(),
                saved.program().steps().stream().map(PipelineMapper::toDTO).toList(), saved.createdBy(),
                saved.createdAt() == null ? null : saved.createdAt().toString());
    }

    /**
     * The job checks the same fields, so both go the same way.
     *
     * @param body {@code null} if the request has none; every field is optional
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if a value does not fit its type
     */
    public static PipelineRunRequest toRequest(long projectId, PipelineRunRequestDTO body) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(PipelineRunRequest.PROJECT_ID, projectId);
        if (body != null) {
            payload.put(PipelineRunRequest.VERSION, body.version());
            payload.put(PipelineRunRequest.DATA, body.data() == null ? null
                    : body.data().stream().map(data -> Map.of(PipelineRunRequest.REF, data.ref())).toList());
            payload.put(PipelineRunRequest.CONFIG, body.config());
            payload.put(PipelineRunRequest.STACK_SNAPSHOT, body.stackSnapshot() == null ? null
                    : body.stackSnapshot().stream().map(PipelineMapper::toMap).toList());
            payload.put(PipelineRunRequest.BATCH, body.batch() == null ? null : toMap(body.batch()));
        }
        return PipelineRunRequest.of(payload);
    }

    private static Map<String, Object> toMap(BatchConfigDTO batch) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(PipelineRunRequest.CHUNK_SIZE, batch.chunkSize());
        map.put(PipelineRunRequest.OVERLAP, batch.overlap());
        map.put(PipelineRunRequest.PARALLELISM, batch.parallelism());
        return map;
    }

    private static Map<String, Object> toMap(StackElementDTO element) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(PipelineRunRequest.TYPE, element.type());
        map.put(PipelineRunRequest.REF, element.ref());
        map.put(PipelineRunRequest.VALUE, element.value());
        map.put(PipelineRunRequest.META, element.meta());
        return map;
    }

    public static PipelineStepDTO toDTO(PipelineStep step) {
        return new PipelineStepDTO(step.kind().name(), step.operation(), step.params().isEmpty() ? null : step.params());
    }
}
