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
package com.merlab.stackflow.contract.alert;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;

import com.merlab.stackflow.contract.common.ErrorDTO;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of {@link AlertExamples}. */
class AlertExamplesTest {

    @Test
    void theExamplesFitTheirClasses() {
        for (String json : List.of(AlertExamples.CREATE, AlertExamples.CREATE_RATE, AlertExamples.CREATE_CROSS,
                AlertExamples.CREATE_ACTIONS,
                AlertExamples.CREATE_MEMORY, AlertExamples.CREATE_FAILURES, AlertExamples.CREATE_QUEUE,
                AlertExamples.UPDATE, AlertExamples.RULE)) {
            assertValid(fromJson(json, AlertRuleDTO.class));
        }
        assertValid(fromJson(AlertExamples.ACKNOWLEDGED, AlertDTO.class));
        for (String json : List.of(AlertExamples.ERROR_STREAM, AlertExamples.ERROR_SCENARIO,
                AlertExamples.ERROR_RULE_NOT_FOUND, AlertExamples.ERROR_NOT_FOUND)) {
            assertValid(fromJson(json, ErrorDTO.class));
        }
    }
}
