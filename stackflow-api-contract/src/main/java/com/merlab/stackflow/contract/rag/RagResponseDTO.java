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
 * Response of {@code POST /rag/query}, and the result of a {@code RAG_QUERY} job. Same shape (and JSON field
 * names) as the reference {@code QueryResponse} (DISENO_CLASES_REST §3.2), own code.
 *
 * <p>{@code success} says the run completed; {@code valid} says the engine's validation passed. An answer can be
 * a success and not valid. {@code finalOutput} is the generated text, in {@code outputFormat}. The answer can be
 * exported to a dataset or file ({@code POST /rag/runs/{jobId}/export}) and then loaded into a pipeline: RAG and
 * MerLabCore never call each other (DISENO_REVISION_2 §9).</p>
 *
 * <p>Example: {@code {"success":true,"valid":true,"useCaseId":"document-summary","outputFormat":"TEXT",
 * "finalOutput":"...","artifacts":[{"type":"SOURCE","id":"rom-9-3","score":0.82,"text":"..."}],"errors":[],
 * "trace":{"traceId":"t-5c1e","flowName":"full-rag","events":[]},
 * "auditResponse":{"validation":"PASSED","security":"ALLOWED"}}}</p>
 *
 * @param success       whether the run completed
 * @param valid         whether the engine's validation passed
 * @param useCaseId     use case that answered
 * @param outputFormat  format of {@code finalOutput}, e.g. {@code TEXT} or {@code JSON}; optional
 * @param finalOutput   the answer; {@code null} if the run did not complete
 * @param artifacts     sources and other pieces, in the engine's order
 * @param errors        engine warnings and errors; empty when none
 * @param trace         how the answer was produced; optional
 * @param auditResponse the engine's checks; optional
 */
public record RagResponseDTO(
        boolean success,
        boolean valid,
        @NotBlank String useCaseId,
        String outputFormat,
        String finalOutput,
        @NotNull List<@NotNull @Valid RagArtifactDTO> artifacts,
        @NotNull List<@NotNull @Valid RagErrorDTO> errors,
        @Valid RagTraceDTO trace,
        @Valid RagAuditDTO auditResponse) {

    /** Whether the engine reported any error or warning. */
    public boolean hasErrors() {
        return errors != null && !errors.isEmpty();
    }
}
