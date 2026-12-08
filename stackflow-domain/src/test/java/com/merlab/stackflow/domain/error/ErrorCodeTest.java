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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ErrorCodeTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "VALIDATION_FAILED, 400",
            "UNAUTHORIZED, 401",
            "FORBIDDEN, 403",
            "NOT_FOUND, 404",
            "CONFLICT, 409",
            "JOB_NOT_FINISHED, 409",
            "ALGORITHM_NOT_EXECUTABLE, 409",
            "CAPABILITY_NOT_SUPPORTED, 409",
            "OPERATION_NOT_ALLOWED, 409",
            "UNPROCESSABLE_RESULT, 422",
            "INTERNAL_ERROR, 500",
            "ENGINE_UNAVAILABLE, 503",
            "ENGINE_NOT_INSTALLED, 503",
            "UPSTREAM_TIMEOUT, 504"
    })
    void everyCodeHasItsHttpStatus(ErrorCode code, int expectedStatus) {
        assertEquals(expectedStatus, code.httpStatus());
    }

    @Test
    void theListIsComplete() {
        assertEquals(14, ErrorCode.values().length, "add new codes to the table above as well");
    }

    @Test
    void everyStatusIsAnHttpError() {
        for (ErrorCode code : ErrorCode.values()) {
            assertTrue(code.httpStatus() >= 400 && code.httpStatus() <= 599, code + " has an error status");
        }
    }

    @Test
    void ragNotInstalledWasReplacedByEngineNotInstalled() {
        List<String> names = Arrays.stream(ErrorCode.values()).map(Enum::name).toList();

        assertTrue(names.contains("ENGINE_NOT_INSTALLED"));
        assertTrue(!names.contains("RAG_NOT_INSTALLED"), "Revisión 2/3 §8: one code for every optional engine");
    }
}
