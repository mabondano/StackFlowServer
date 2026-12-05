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
package com.merlab.stackflow.contract.job;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.Map;

/**
 * Body of {@code POST /jobs}: starts a job. The server answers {@code 202 Accepted} with a {@code Location}
 * header pointing to {@code /jobs/{jobId}}.
 *
 * <p>{@code type} must be one of {@link JobTypes}. The shape of {@code payload} depends on the type and is
 * checked by the job handler when the job is created (an invalid payload gives 400, not a failed job).
 * A type whose engine is not installed (e.g. {@code RAG_QUERY} without PegasusRAG) gives 503.</p>
 *
 * <p>Example: {@code {"type":"ML_ALGORITHM","payload":{"algorithmId":"kmeans","params":{"k":3}}}}</p>
 *
 * @param type    job type, see {@link JobTypes}
 * @param payload type-specific input as a JSON object; optional, {@code null} means empty
 */
public record CreateJobDTO(
        @NotBlank @Pattern(regexp = JobTypes.PATTERN) String type,
        Map<String, Object> payload) {

    /** The payload, never {@code null}. */
    public Map<String, Object> payloadOrEmpty() {
        return payload == null ? Map.of() : payload;
    }
}
