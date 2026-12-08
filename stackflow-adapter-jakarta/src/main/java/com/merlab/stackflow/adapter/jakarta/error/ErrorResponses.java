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
package com.merlab.stackflow.adapter.jakarta.error;

import com.merlab.stackflow.contract.common.ErrorDTO;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** Small helpers shared by the exception mappers. */
final class ErrorResponses {

    /** Header with the id that ties a request to its log lines (filled by {@code CorrelationIdFilter}, B3.1). */
    static final String CORRELATION_HEADER = "X-Correlation-Id";

    private ErrorResponses() {
    }

    /** The correlation id of the request, or {@code null} if there is none. */
    static String correlationId(HttpHeaders headers) {
        if (headers == null) {
            return null;
        }
        String value = headers.getHeaderString(CORRELATION_HEADER);
        return value == null || value.isBlank() ? null : value;
    }

    /** JSON response with the status of the error body. */
    static Response json(ErrorDTO body) {
        return Response.status(body.status()).type(MediaType.APPLICATION_JSON_TYPE).entity(body).build();
    }
}
