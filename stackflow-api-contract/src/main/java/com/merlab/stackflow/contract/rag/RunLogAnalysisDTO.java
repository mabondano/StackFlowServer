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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

/**
 * Response of {@code GET /rag/run-logs/{id}/analysis}: what the engine's run log says about one run, read from it
 * (the miniserver's {@code /run-logs/analyze}). Nothing is written: the miniserver also saved the analysis as a
 * file; the REST API only returns it.
 *
 * <p>The texts ({@code status}, {@code guardrailStatus}, {@code model}) are as the log has them and are not fixed
 * here. No file path is returned.</p>
 *
 * <p>Example: {@code {"id":"2026-12-05_120000_document-summary","runId":"r-81","timestamp":"2026-12-05T12:00:00Z",
 * "useCaseId":"document-summary","sessionId":"s1","status":"COMPLETED","valid":true,"durationMs":1240,
 * "model":"llama3.1:8b","guardrailStatus":"ALLOWED","sources":["rom-9-3"],"errors":[]}}</p>
 *
 * @param id              log name
 * @param runId           run id in the log; optional
 * @param timestamp       run time as written in the log; optional
 * @param useCaseId       use case; optional
 * @param sessionId       conversation; optional
 * @param command         miniserver command that started it; optional
 * @param status          run status
 * @param valid           whether the answer passed validation
 * @param durationMs      how long it took, in milliseconds
 * @param model           LLM used; optional
 * @param guardrailStatus result of the guardrails; optional
 * @param sources         ids of the sources used; empty when none
 * @param errors          errors in the log; empty when none
 */
public record RunLogAnalysisDTO(
        @NotBlank String id,
        String runId,
        String timestamp,
        String useCaseId,
        String sessionId,
        String command,
        @NotBlank String status,
        boolean valid,
        @PositiveOrZero long durationMs,
        String model,
        String guardrailStatus,
        @NotNull List<@NotNull String> sources,
        @NotNull List<@NotNull String> errors) {

    /** Whether the log recorded any error. */
    public boolean hasErrors() {
        return errors != null && !errors.isEmpty();
    }
}
