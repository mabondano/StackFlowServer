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
package com.merlab.stackflow.contract.stack;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;

import com.merlab.stackflow.contract.common.ErrorDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Every example of {@link StackExamples} fits its DTO and is valid. */
class StackExamplesTest {

    @ParameterizedTest
    @ValueSource(strings = {StackExamples.EVALUATE_VARIABLES, StackExamples.EVALUATE_SINE,
        StackExamples.EVALUATE_DUP, StackExamples.EVALUATE_RSI, StackExamples.EVALUATE_PRICES,
        StackExamples.EVALUATE_PLOT, StackExamples.EVALUATE_FFT})
    void expressions(String json) {
        assertValid(fromJson(json, RpnEvaluateDTO.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {StackExamples.RESULT_VARIABLES, StackExamples.RESULT_FFT})
    void results(String json) {
        assertValid(fromJson(json, RpnResultDTO.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {StackExamples.SESSION_EMPTY, StackExamples.SESSION_PUSHED, StackExamples.SESSION_APPLIED})
    void sessions(String json) {
        assertValid(fromJson(json, StackSessionDTO.class));
    }

    @Test
    void theOthers() {
        assertValid(fromJson(StackExamples.PUSH, StackPushDTO.class));
        assertValid(fromJson(StackExamples.APPLY, StackApplyDTO.class));
        assertValid(fromJson(StackExamples.SNAPSHOT, StackSnapshotDTO.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {StackExamples.ERROR_EXPRESSION, StackExamples.ERROR_REFERENCE, StackExamples.ERROR_TOKEN,
        StackExamples.ERROR_VALUE,
        StackExamples.ERROR_TOO_FEW, StackExamples.ERROR_EMPTY, StackExamples.ERROR_FULL,
        StackExamples.ERROR_TOO_MANY_SESSIONS, StackExamples.ERROR_NOT_FOUND})
    void errors(String json) {
        assertValid(fromJson(json, ErrorDTO.class));
    }
}
