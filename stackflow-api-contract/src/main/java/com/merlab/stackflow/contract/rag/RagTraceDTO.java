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
package com.merlab.stackflow.contract.rag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * How the engine produced an answer, {@link RagResponseDTO#trace()}: the flow that ran and its operator events in
 * order. The full run log is at {@code /rag/run-logs}.
 *
 * <p>Example: {@code {"traceId":"t-5c1e","flowName":"full-rag","orchestrationMode":"FULL_RAG",
 * "events":[{"operator":"retrieve","type":"COMPLETED","durationMs":38}]}}</p>
 *
 * @param traceId           id of this run's trace
 * @param flowName          flow that ran
 * @param orchestrationMode mode used; optional
 * @param events            operator events, in order
 */
public record RagTraceDTO(
        @NotBlank String traceId,
        @NotBlank String flowName,
        String orchestrationMode,
        @NotNull List<@NotNull @Valid RagTraceEventDTO> events) {

    /** Sum of the events' durations, in milliseconds. */
    public long totalDurationMs() {
        return events == null ? 0 : events.stream().mapToLong(RagTraceEventDTO::durationMs).sum();
    }
}
