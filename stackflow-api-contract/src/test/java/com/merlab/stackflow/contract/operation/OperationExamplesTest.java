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
package com.merlab.stackflow.contract.operation;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.common.ErrorDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Every example of {@link OperationExamples} fits its DTO and is valid. */
class OperationExamplesTest {

    @Test
    void operation() {
        assertValid(fromJson(OperationExamples.FFT, OperationDTO.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {OperationExamples.ERROR_SOURCE, OperationExamples.ERROR_NOT_FOUND,
        OperationExamples.ERROR_INPUTS, OperationExamples.ERROR_ALGORITHM})
    void errors(String json) {
        assertValid(fromJson(json, ErrorDTO.class));
    }

    @Test
    void requests() {
        assertValid(fromJson(OperationExamples.EXECUTE_MOVAVG, OperationExecuteDTO.class));
        OperationRequests.ALL.forEach(request -> assertValid(fromJson(request.body(), OperationExecuteDTO.class)));
        assertEquals(OperationRequests.ALL.size(), OperationRequests.ALL.stream().map(OperationRequests.Request::name)
                .distinct().count());
    }

    @ParameterizedTest
    @ValueSource(strings = {OperationExamples.RESULT_FFT, OperationExamples.RESULT_PLUS})
    void results(String json) {
        assertValid(fromJson(json, OperationResultDTO.class));
    }

    @Test
    void theNamesAreTheOnesOfThePattern() {
        assertEquals(OperationDTO.SOURCE_PATTERN, String.join("|", OperationSources.MERLABCORE_RPN, OperationSources.STACK,
                OperationSources.MERLABCORE_ALGORITHM, OperationSources.PLUGIN, OperationSources.MERLYNIX));
    }
}
