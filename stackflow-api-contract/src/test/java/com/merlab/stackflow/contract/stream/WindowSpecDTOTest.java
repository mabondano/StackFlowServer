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
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violations;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link WindowSpecDTO} and the {@link ConsistentWindow} rules. */
class WindowSpecDTOTest {

    @Test
    void documentedExamplesAreValid() {
        WindowSpecDTO audio = fromJson("{\"type\":\"TUMBLING\",\"unit\":\"COUNT\",\"size\":4096}", WindowSpecDTO.class);
        assertEquals(WindowSpecDTO.tumblingCount(4096), audio);
        assertEquals("{\"type\":\"TUMBLING\",\"unit\":\"COUNT\",\"size\":4096}", toJson(audio));
        assertValid(audio);
        assertEquals(4096L, audio.slideOrSize());
        WindowSpecDTO hourly = WindowSpecDTO.slidingTime(3_600_000, 60_000);
        assertEquals(hourly, fromJson("{\"type\":\"SLIDING\",\"unit\":\"MILLISECONDS\",\"size\":3600000,"
                + "\"slide\":60000}", WindowSpecDTO.class));
        assertEquals(hourly, roundTrip(hourly, WindowSpecDTO.class));
        assertValid(hourly);
        assertEquals(60_000L, hourly.slideOrSize());
    }

    @Test
    void edgeCasesThatAreAllowed() {
        assertValid(new WindowSpecDTO("TUMBLING", "MILLISECONDS", 1_000L, 1_000L));
        assertValid(new WindowSpecDTO("SLIDING", "COUNT", 100L, 100L));
        assertValid(new WindowSpecDTO("SLIDING", "COUNT", 100L, 1L));
        assertValid(WindowSpecDTO.tumblingCount(WindowSpecDTO.MAX_COUNT));
        assertValid(new WindowSpecDTO("TUMBLING", "MILLISECONDS", WindowSpecDTO.MAX_MILLISECONDS, null));
    }

    @Test
    void slideMustMatchTheType() {
        assertEquals(Set.of("slide"), violatedFields(new WindowSpecDTO("SLIDING", "COUNT", 100L, null)));
        assertEquals("a SLIDING window needs a slide",
                violations(new WindowSpecDTO("SLIDING", "COUNT", 100L, null)).iterator().next().getMessage());
        assertEquals(Set.of("slide"), violatedFields(new WindowSpecDTO("SLIDING", "COUNT", 100L, 101L)));
        assertEquals(Set.of("slide"), violatedFields(new WindowSpecDTO("TUMBLING", "COUNT", 100L, 50L)));
    }

    @Test
    void sizeIsLimitedByUnit() {
        assertEquals(Set.of("size"), violatedFields(WindowSpecDTO.tumblingCount(WindowSpecDTO.MAX_COUNT + 1)));
        assertEquals(Set.of("size"), violatedFields(new WindowSpecDTO("TUMBLING", "MILLISECONDS",
                WindowSpecDTO.MAX_MILLISECONDS + 1, null)));
        // A COUNT size that is fine as milliseconds, and the reverse.
        assertValid(new WindowSpecDTO("TUMBLING", "MILLISECONDS", WindowSpecDTO.MAX_COUNT + 1, null));
        assertEquals(Set.of("size", "slide"), violatedFields(new WindowSpecDTO("SLIDING", "COUNT",
                WindowSpecDTO.MAX_COUNT + 1, null)));
    }

    @Test
    void singleFieldsAreChecked() {
        assertEquals(Set.of("type", "unit", "size"), violatedFields(new WindowSpecDTO("SESSION", "HOURS", null, null)));
        assertEquals(Set.of("size", "slide"), violatedFields(new WindowSpecDTO("SLIDING", "COUNT", 0L, -1L)));
        assertEquals(Set.of("type", "unit"), violatedFields(new WindowSpecDTO(null, "", 10L, null)));
    }
}
