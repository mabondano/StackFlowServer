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
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Response of {@code GET /rag/run-logs?limit=}: the most recent run logs, newest first, without their entries
 * (reference shape {@code RunLogListResponse}).
 *
 * <p>Example: {@code {"items":[{"id":"2026-12-05_120000_document-summary","status":"COMPLETED","durationMs":1240}]}}
 * </p>
 *
 * @param items the logs, newest first
 */
public record RunLogListDTO(
        @NotNull List<@NotNull @Valid RunLogDTO> items) {

    /** Logs returned when {@code limit} is not given. */
    public static final int DEFAULT_LIMIT = 20;

    /** Most logs one call returns. */
    public static final int MAX_LIMIT = 200;
}
