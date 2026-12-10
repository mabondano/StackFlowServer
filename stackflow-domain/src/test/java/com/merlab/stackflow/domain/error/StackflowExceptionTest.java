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
package com.merlab.stackflow.domain.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class StackflowExceptionTest {

    static Stream<Arguments> everyException() {
        return Stream.of(
                Arguments.of(new ValidationFailedException("Request is invalid"), ErrorCode.VALIDATION_FAILED, 400),
                Arguments.of(new NotFoundException("Job 4711 does not exist"), ErrorCode.NOT_FOUND, 404),
                Arguments.of(new UnauthorizedException("Invalid user name or password"), ErrorCode.UNAUTHORIZED, 401),
                Arguments.of(new ForbiddenException("Only the owner or an ADMIN may change project 4"),
                        ErrorCode.FORBIDDEN, 403),
                Arguments.of(new ConflictException("A pipeline named 'eurusd-daily' already exists"),
                        ErrorCode.CONFLICT, 409),
                Arguments.of(new JobNotFinishedException("Job 4711 is still RUNNING"), ErrorCode.JOB_NOT_FINISHED, 409),
                Arguments.of(new AlgorithmNotExecutableException("Algorithm 'kmeans-demo' is not executable"),
                        ErrorCode.ALGORITHM_NOT_EXECUTABLE, 409),
                Arguments.of(new CapabilityNotSupportedException("Conversations are kept in memory only"),
                        ErrorCode.CAPABILITY_NOT_SUPPORTED, 409),
                Arguments.of(new UnprocessableResultException("Answer failed the audit", Map.of("valid", false)),
                        ErrorCode.UNPROCESSABLE_RESULT, 422),
                Arguments.of(new EngineUnavailableException("modelforge", "ModelForge does not answer"),
                        ErrorCode.ENGINE_UNAVAILABLE, 503),
                Arguments.of(new EngineNotInstalledException("pegasus"), ErrorCode.ENGINE_NOT_INSTALLED, 503),
                Arguments.of(new UpstreamTimeoutException("modelforge", "ModelForge did not answer in 30 s", null),
                        ErrorCode.UPSTREAM_TIMEOUT, 504));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("everyException")
    void everyExceptionCarriesItsCodeAndStatus(StackflowException e, ErrorCode code, int status) {
        assertEquals(code, e.code());
        assertEquals(status, e.code().httpStatus());
        assertInstanceOf(RuntimeException.class, e);
    }

    @Test
    void validationDetailsAreKeptAndCannotBeChanged() {
        List<ErrorDetail> details = new ArrayList<>(List.of(
                new ErrorDetail("username", "must not be blank"),
                new ErrorDetail("password", "size must be between 0 and 200")));
        ValidationFailedException e = new ValidationFailedException("Request is invalid", details);
        details.clear();

        assertEquals(2, e.details().size());
        assertEquals("username", e.details().get(0).field());
        assertThrows(UnsupportedOperationException.class, () -> e.details().add(new ErrorDetail(null, "x")));
    }

    @Test
    void detailsAreNeverNull() {
        assertTrue(new NotFoundException("Job 4711 does not exist").details().isEmpty());
        assertTrue(new ValidationFailedException("Request is invalid", null).details().isEmpty());
    }

    @Test
    void conflictSubclassesAreConflicts() {
        assertInstanceOf(ConflictException.class, new JobNotFinishedException("Job 4711 is still RUNNING"));
        assertInstanceOf(ConflictException.class, new AlgorithmNotExecutableException("x"));
        assertInstanceOf(ConflictException.class, new CapabilityNotSupportedException("x"));
    }

    @Test
    void conflictAcceptsOtherConflictCodesOnly() {
        ConflictException e = new ConflictException(ErrorCode.OPERATION_NOT_ALLOWED, "Operation not allowed here");

        assertEquals(ErrorCode.OPERATION_NOT_ALLOWED, e.code());
        assertThrows(IllegalArgumentException.class, () -> new ConflictException(ErrorCode.NOT_FOUND, "x"));
    }

    @Test
    void engineNotInstalledNamesTheEngine() {
        EngineNotInstalledException e = new EngineNotInstalledException("pegasus");

        assertInstanceOf(EngineUnavailableException.class, e);
        assertEquals("pegasus", e.engine());
        assertEquals("Engine 'pegasus' is not installed", e.getMessage());
        assertEquals(List.of(new ErrorDetail("engine", "pegasus")), e.details());
    }

    @Test
    void causeIsKept() {
        SocketTimeoutException cause = new SocketTimeoutException("Read timed out");
        UpstreamTimeoutException e = new UpstreamTimeoutException("modelforge", "ModelForge did not answer", cause);

        assertSame(cause, e.getCause());
        assertEquals("modelforge", e.upstream());
        assertNull(new NotFoundException("x").getCause());
    }

    @Test
    void unprocessableResultCarriesTheResult() {
        Map<String, Object> result = Map.of("valid", false, "errors", List.of("no sources"));

        assertSame(result, new UnprocessableResultException("Answer failed the audit", result).result());
    }

    @Test
    void errorDetailNeedsAMessage() {
        assertThrows(NullPointerException.class, () -> new ErrorDetail("field", null));
        assertNull(new ErrorDetail(null, "general problem").field());
    }
}
