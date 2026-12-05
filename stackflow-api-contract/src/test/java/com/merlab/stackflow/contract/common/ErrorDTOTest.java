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
package com.merlab.stackflow.contract.common;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ErrorDTOTest {

    private static ErrorDTO validationError() {
        return new ErrorDTO("VALIDATION_FAILED", 400, "The request is not valid", "7f3c-1a",
                List.of(new ErrorDetailDTO("name", "must not be blank"),
                        new ErrorDetailDTO(null, "at least one step is required")));
    }

    @Test
    void roundTripKeepsAllFields() {
        ErrorDTO error = validationError();
        assertEquals(error, roundTrip(error, ErrorDTO.class));
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"code\":\"NOT_FOUND\",\"status\":404,\"message\":\"Signal 12 not found\","
                + "\"correlationId\":\"abc\",\"details\":[]}";
        assertEquals(new ErrorDTO("NOT_FOUND", 404, "Signal 12 not found", "abc", List.of()),
                fromJson(json, ErrorDTO.class));
    }

    @Test
    void optionalFieldsAreLeftOutWhenNull() {
        String json = toJson(new ErrorDTO("INTERNAL_ERROR", 500, "Unexpected error", null, null));
        assertFalse(json.contains("correlationId"));
        assertFalse(json.contains("details"));
    }

    @Test
    void completeErrorIsValid() {
        assertValid(validationError());
    }

    @Test
    void codeAndMessageAreRequired() {
        assertEquals(Set.of("code", "message"), violatedFields(new ErrorDTO(" ", 400, "", null, null)));
    }

    @Test
    void statusMustBeAnErrorStatus() {
        assertEquals(Set.of("status"), violatedFields(new ErrorDTO("OK", 200, "not an error", null, null)));
        assertEquals(Set.of("status"), violatedFields(new ErrorDTO("WEIRD", 600, "out of range", null, null)));
    }

    @Test
    void detailsAreValidatedToo() {
        ErrorDTO error = new ErrorDTO("VALIDATION_FAILED", 400, "invalid", null,
                List.of(new ErrorDetailDTO("name", "")));
        assertEquals(Set.of("details[0].message"), violatedFields(error));
    }
}
