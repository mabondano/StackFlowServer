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
package com.merlab.stackflow.contract.support;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Shows how DTO tests use the support classes: every DTO test in group A follows this pattern. */
class SupportExampleTest {

    /** A test-only DTO, shaped like the real ones (record + Bean Validation). */
    record SampleDTO(@NotBlank String name, @Min(0) int count, String note) {
    }

    @Test
    void roundTripKeepsTheValue() {
        SampleDTO dto = new SampleDTO("fft", 3, "ok");
        assertEquals(dto, roundTrip(dto, SampleDTO.class));
    }

    @Test
    void nullFieldsAreLeftOutOfTheJson() {
        assertFalse(toJson(new SampleDTO("fft", 3, null)).contains("note"));
    }

    @Test
    void unknownPropertiesAreRejected() {
        assertThrows(IllegalStateException.class,
                () -> fromJson("{\"name\":\"fft\",\"count\":1,\"typo\":true}", SampleDTO.class));
    }

    @Test
    void validDtoHasNoViolations() {
        assertValid(new SampleDTO("fft", 0, null));
    }

    @Test
    void invalidDtoReportsEachViolatedField() {
        assertEquals(Set.of("count", "name"), violatedFields(new SampleDTO(" ", -1, null)));
    }
}
