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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.common.ErrorDetailDTO;
import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.Test;

class ErrorDTOFactoryTest {

    private static final String CORRELATION_ID = "7f3c2a90-1b4e-4c55-9d0e-2f6a8b1c3d4e";

    private final ErrorDTOFactory prod = new ErrorDTOFactory(ErrorDetailPolicy.PROD);
    private final ErrorDTOFactory dev = new ErrorDTOFactory(ErrorDetailPolicy.DEV);

    @Test
    void stackflowExceptionGivesItsCodeStatusAndMessage() {
        ErrorDTO dto = prod.from(new NotFoundException("Job 4711 does not exist"), CORRELATION_ID);

        assertEquals(new ErrorDTO("NOT_FOUND", 404, "Job 4711 does not exist", CORRELATION_ID, List.of()), dto);
    }

    @Test
    void validationDetailsReachTheClient() {
        ValidationFailedException error = new ValidationFailedException("Request is invalid", List.of(
                new ErrorDetail("username", "must not be blank"),
                new ErrorDetail("password", "size must be between 0 and 200")));

        ErrorDTO dto = prod.from(error, CORRELATION_ID);

        assertEquals("VALIDATION_FAILED", dto.code());
        assertEquals(400, dto.status());
        assertEquals(List.of(new ErrorDetailDTO("username", "must not be blank"),
                new ErrorDetailDTO("password", "size must be between 0 and 200")), dto.details());
    }

    @Test
    void engineNotInstalledNamesTheEngine() {
        ErrorDTO dto = prod.from(new EngineNotInstalledException("pegasus"), CORRELATION_ID);

        assertEquals("ENGINE_NOT_INSTALLED", dto.code());
        assertEquals(503, dto.status());
        assertEquals(List.of(new ErrorDetailDTO("engine", "pegasus")), dto.details());
    }

    @Test
    void unexpectedErrorInProductionShowsNoInternals() {
        RuntimeException error = new IllegalStateException("pool exhausted",
                new SQLException("Connection refused: localhost:3307"));

        ErrorDTO dto = prod.internalError(error, CORRELATION_ID);

        assertEquals("INTERNAL_ERROR", dto.code());
        assertEquals(500, dto.status());
        assertEquals(ErrorDetailPolicy.INTERNAL_ERROR_MESSAGE, dto.message());
        assertEquals(CORRELATION_ID, dto.correlationId());
        assertTrue(dto.details().isEmpty());
        assertFalse(dto.toString().contains("3307"), "no internal text leaks to the client");
        assertFalse(dto.toString().contains("SQLException"));
    }

    @Test
    void unexpectedErrorInDevelopmentShowsClassAndCauses() {
        RuntimeException error = new IllegalStateException("pool exhausted",
                new SQLException("Connection refused: localhost:3307"));

        ErrorDTO dto = dev.internalError(error, CORRELATION_ID);

        assertEquals("pool exhausted", dto.message());
        assertEquals(List.of(
                new ErrorDetailDTO("exception", "java.lang.IllegalStateException"),
                new ErrorDetailDTO("cause", "java.sql.SQLException: Connection refused: localhost:3307")),
                dto.details());
    }

    @Test
    void developmentAddsTheClassAfterTheRealDetails() {
        ErrorDTO dto = dev.from(new EngineNotInstalledException("pegasus"), CORRELATION_ID);

        assertEquals(List.of(new ErrorDetailDTO("engine", "pegasus"),
                new ErrorDetailDTO("exception", EngineNotInstalledException.class.getName())), dto.details());
    }

    @Test
    void causeChainIsLimitedToFive() {
        Throwable root = new RuntimeException("level 0");
        Throwable current = root;
        for (int i = 1; i <= 10; i++) {
            current = new RuntimeException("level " + i, current);
        }

        ErrorDTO dto = dev.internalError(current, CORRELATION_ID);

        assertEquals(1 + 5, dto.details().size(), "the class plus at most five causes");
    }

    @Test
    void ofBuildsAnyCodeAndFallsBackToTheCodeName() {
        ErrorDTO dto = prod.of(ErrorCode.FORBIDDEN, null, null, null);

        assertEquals(new ErrorDTO("FORBIDDEN", 403, "FORBIDDEN", null, List.of()), dto);
    }

    @Test
    void statusWithOwnCodeUsesThatCode() {
        assertEquals(ErrorCode.NOT_FOUND, ErrorDTOFactory.codeForStatus(404));
        assertEquals(ErrorCode.UNAUTHORIZED, ErrorDTOFactory.codeForStatus(401));
        assertEquals(ErrorCode.UPSTREAM_TIMEOUT, ErrorDTOFactory.codeForStatus(504));
    }

    @Test
    void statusWithoutOwnCodeKeepsTheStatus() {
        ErrorDTO methodNotAllowed = prod.forStatus(405, "HTTP 405 Method Not Allowed", CORRELATION_ID);
        ErrorDTO badGateway = prod.forStatus(502, null, CORRELATION_ID);

        assertEquals(new ErrorDTO("VALIDATION_FAILED", 405, "HTTP 405 Method Not Allowed", CORRELATION_ID, List.of()),
                methodNotAllowed);
        assertEquals(new ErrorDTO("INTERNAL_ERROR", 502, "INTERNAL_ERROR", CORRELATION_ID, List.of()), badGateway);
    }

    @Test
    void policyFlags() {
        assertFalse(ErrorDetailPolicy.PROD.includeDetails());
        assertTrue(ErrorDetailPolicy.DEV.includeDetails());
    }
}
