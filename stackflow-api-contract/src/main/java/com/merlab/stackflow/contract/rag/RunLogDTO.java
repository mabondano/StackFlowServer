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
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * One PegasusRAG run log (reference shape {@code RunLogResponse}, DISENO_CLASES_REST §3.9): {@code GET
 * /rag/run-logs/{id}} with all {@code entries}, and the items of {@link RunLogListDTO} without them. Read-only:
 * the engine writes the logs.
 *
 * <p>{@code id} is the log's name, never a path; {@code GET /rag/run-logs/{id}/raw} returns its text and
 * {@code /analysis} its {@link RunLogAnalysisDTO}. {@code status} comes from the engine and is not fixed here.</p>
 *
 * <p>Example: {@code {"id":"2026-12-05_120000_document-summary","flowName":"full-rag",
 * "useCaseId":"document-summary","status":"COMPLETED","startedAt":"2026-12-05T12:00:00Z","durationMs":1240,
 * "entries":[{"seq":1,"timestamp":"2026-12-05T12:00:00.010Z","level":"INFO","operator":"retrieve",
 * "message":"4 sources"}]}}</p>
 *
 * @param id         log name, without {@code /} or {@code \}, at most 200 characters
 * @param flowName   flow that ran; optional
 * @param useCaseId  use case; optional
 * @param status     run status as the engine gives it
 * @param startedAt  when the run started (ISO-8601); optional
 * @param durationMs how long it took, in milliseconds
 * @param entries    log entries in order; {@code null} in the list
 */
public record RunLogDTO(
        @NotBlank @Size(max = 200) @Pattern(regexp = "[^/\\\\]+") String id,
        String flowName,
        String useCaseId,
        @NotBlank String status,
        String startedAt,
        @PositiveOrZero long durationMs,
        List<@NotNull @Valid RunLogEntryDTO> entries) {

    /** The same log without its entries, as in the list. */
    public RunLogDTO withoutEntries() {
        return new RunLogDTO(id, flowName, useCaseId, status, startedAt, durationMs, null);
    }
}
