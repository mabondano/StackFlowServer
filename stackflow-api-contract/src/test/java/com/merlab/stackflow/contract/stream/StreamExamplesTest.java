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
package com.merlab.stackflow.contract.stream;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;

import com.merlab.stackflow.contract.common.ErrorDTO;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of {@link StreamExamples}. */
class StreamExamplesTest {

    @Test
    void theExamplesFitTheirClasses() {
        for (String json : List.of(StreamExamples.CREATE, StreamExamples.CREATE_TIME, StreamExamples.CREATE_KRAKEN,
                StreamExamples.CREATE_BINANCE, StreamExamples.CREATE_FILE, StreamExamples.UPDATE,
                StreamExamples.STREAM, StreamExamples.RUNNING, StreamExamples.STOPPED)) {
            assertValid(fromJson(json, StreamDTO.class));
        }
        assertValid(fromJson(StreamExamples.EVENTS, StreamEventBatchDTO.class));
        assertValid(fromJson(StreamExamples.EVENTS_TIME, StreamEventBatchDTO.class));
        for (String json : List.of(StreamExamples.ERROR_NO_PIPELINE, StreamExamples.ERROR_NOT_CREATOR,
                StreamExamples.ERROR_NOT_FOUND, StreamExamples.ERROR_RUNNING, StreamExamples.ERROR_MISSING,
                StreamExamples.ERROR_NOT_RUNNING, StreamExamples.ERROR_TIMESTAMP, StreamExamples.ERROR_NOT_STARTED)) {
            assertValid(fromJson(json, ErrorDTO.class));
        }
    }
}
