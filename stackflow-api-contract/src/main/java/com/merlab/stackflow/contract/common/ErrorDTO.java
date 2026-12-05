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
package com.merlab.stackflow.contract.common;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

/**
 * Body of every error response of the StackFlow API (DISENO_CLASES_REST §3.8, DISENO_REST_UNIFICADO §6).
 *
 * <p>Example:</p>
 * <pre>{"code":"ENGINE_NOT_INSTALLED","status":503,"message":"PegasusRAG is not installed",
 *  "correlationId":"7f3c…","details":[]}</pre>
 *
 * @param code          stable machine-readable error code (e.g. {@code NOT_FOUND}, {@code VALIDATION_FAILED})
 * @param status        HTTP status sent with the error (400–599)
 * @param message       human-readable description
 * @param correlationId value of the {@code X-Correlation-Id} header of the request, to find it in the logs
 * @param details       optional details, e.g. one entry per invalid field
 */
public record ErrorDTO(
        @NotBlank String code,
        @Min(400) @Max(599) int status,
        @NotBlank String message,
        String correlationId,
        List<@Valid ErrorDetailDTO> details) {
}
