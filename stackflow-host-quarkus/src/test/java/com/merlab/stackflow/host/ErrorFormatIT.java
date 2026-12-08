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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

/**
 * Black-box test of the error format (B5.2, R5): errors of the running server are an {@link ErrorDTO} with the
 * correlation id of the request, in the body and in the {@code X-Correlation-Id} header.
 *
 * <p>Invalid JSON needs an endpoint that reads a body; the first one is {@code POST /auth/login}, so that case is
 * added in C3.2 (decided by the user on 08.12.2026).</p>
 */
class ErrorFormatIT extends AbstractStackflowIT {

    private static final String CORRELATION = "X-Correlation-Id";
    private static final String UNKNOWN = ApiPaths.API_BASE + "/no-such-endpoint";
    private static final String INFO = ApiPaths.API_BASE + ApiPaths.Info.RESOURCE;
    private static final String LOGIN = ApiPaths.API_BASE + ApiPaths.Auth.RESOURCE + ApiPaths.Auth.LOGIN;

    /** Default Jackson: an unknown field is an error, so the body must be exactly an ErrorDTO. */
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void unknownPathGivesNotFound() throws Exception {
        HttpResponse<String> response = get(UNKNOWN);
        ErrorDTO error = errorOf(response, 404);

        assertEquals("NOT_FOUND", error.code());
        assertFalse(error.message().isBlank(), "message");
        assertEquals(response.headers().firstValue(CORRELATION).orElse(null), error.correlationId(),
                "the body carries the correlation id of the response header");
    }

    @Test
    void theCallersCorrelationIdComesBackInTheError() throws Exception {
        HttpResponse<String> response = get(UNKNOWN, CORRELATION, "it-error-b52");
        ErrorDTO error = errorOf(response, 404);

        assertEquals("it-error-b52", error.correlationId());
        assertEquals("it-error-b52", response.headers().firstValue(CORRELATION).orElse(null));
    }

    /**
     * Wrong method: 405 as an ErrorDTO. Quarkus REST sends no {@code Allow} header with its 405 (seen in B5.2),
     * so it is not checked; the mapper would keep one if it came.
     */
    @Test
    void wrongMethodGivesMethodNotAllowed() throws Exception {
        HttpResponse<String> response = send("DELETE", INFO);
        ErrorDTO error = errorOf(response, 405);

        assertEquals("VALIDATION_FAILED", error.code(), "nearest code for 405");
        assertEquals(response.headers().firstValue(CORRELATION).orElse(null), error.correlationId(),
                "the body carries the correlation id of the response header");
    }

    /** A body that is not JSON at all: 400 as an ErrorDTO (C3.2). */
    @Test
    void invalidJsonGivesBadRequest() throws Exception {
        HttpResponse<String> response = sendJson("POST", LOGIN, "{\"username\":");
        ErrorDTO error = errorOf(response, 400);

        assertEquals("VALIDATION_FAILED", error.code());
        assertEquals(response.headers().firstValue(CORRELATION).orElse(null), error.correlationId(),
                "the body carries the correlation id of the response header");
    }

    /** The response has the status and is a JSON ErrorDTO whose status matches. */
    private static ErrorDTO errorOf(HttpResponse<String> response, int status) throws Exception {
        assertEquals(status, response.statusCode(), "status; body: " + response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"),
                "JSON error body");
        ErrorDTO error = JSON.readValue(response.body(), ErrorDTO.class);
        assertEquals(status, error.status(), "status in the body");
        return error;
    }
}
