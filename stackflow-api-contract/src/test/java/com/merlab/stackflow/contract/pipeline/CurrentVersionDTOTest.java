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
package com.merlab.stackflow.contract.pipeline;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link CurrentVersionDTO} and {@link BatchConfigDTO}. */
class CurrentVersionDTOTest {

    @Test
    void currentVersionRequestAndResponse() {
        CurrentVersionDTO request = fromJson("{\"version\":2}", CurrentVersionDTO.class);
        assertEquals(CurrentVersionDTO.of(2), request);
        assertValid(request);
        CurrentVersionDTO response = new CurrentVersionDTO(4L, 2);
        assertEquals("{\"projectId\":4,\"version\":2}", toJson(response));
        assertEquals(response, roundTrip(response, CurrentVersionDTO.class));
        assertEquals(Set.of("version"), violatedFields(fromJson("{}", CurrentVersionDTO.class)));
        assertEquals(Set.of("projectId", "version"), violatedFields(new CurrentVersionDTO(0L, 0)));
    }

    @Test
    void batchConfigRoundTripsAndHasDefaults() {
        BatchConfigDTO config = fromJson("{\"chunkSize\":65536,\"overlap\":19,\"parallelism\":4}", BatchConfigDTO.class);
        assertEquals(new BatchConfigDTO(65_536, 19, 4), config);
        assertEquals(config, roundTrip(config, BatchConfigDTO.class));
        assertEquals("{\"chunkSize\":65536,\"overlap\":19,\"parallelism\":4}", toJson(config));
        assertValid(config);
        assertEquals(65_536, config.chunkSizeOrDefault());
        assertEquals(19, config.overlapOrDefault());
        assertEquals(4, config.parallelismOrDefault());
        BatchConfigDTO empty = fromJson("{}", BatchConfigDTO.class);
        assertValid(empty);
        assertEquals(BatchConfigDTO.DEFAULT_CHUNK_SIZE, empty.chunkSizeOrDefault());
        assertEquals(BatchConfigDTO.DEFAULT_OVERLAP, empty.overlapOrDefault());
        assertEquals(BatchConfigDTO.DEFAULT_PARALLELISM, empty.parallelismOrDefault());
        assertEquals("{}", toJson(empty));
    }

    @Test
    void batchConfigLimitsAreChecked() {
        assertEquals(Set.of("chunkSize", "overlap", "parallelism"), violatedFields(new BatchConfigDTO(0, -1, 0)));
        assertEquals(Set.of("chunkSize", "parallelism"), violatedFields(new BatchConfigDTO(
                BatchConfigDTO.MAX_CHUNK_SIZE + 1, null, BatchConfigDTO.MAX_PARALLELISM + 1)));
        assertValid(new BatchConfigDTO(BatchConfigDTO.MAX_CHUNK_SIZE, 0, BatchConfigDTO.MAX_PARALLELISM));
    }
}
