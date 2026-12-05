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
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.core.type.TypeReference;
import com.merlab.stackflow.contract.common.PageDTO;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OperationDTOTest {

    private static OperationDTO fft() {
        return new OperationDTO("fft", "Fast Fourier transform", "spectral", 1, "Spectrum of a signal",
                "signal:12 fft", "MERLABCORE_RPN", false);
    }

    private static OperationDTO plus() {
        return new OperationDTO("+", "Add", "arithmetic", 2, null, "2 3 +", "MERLABCORE_RPN", false);
    }

    private static OperationDTO kmeans() {
        return new OperationDTO("kmeans", "k-means clustering", "clustering", 1, null, null, "MERLABCORE_ALGORITHM",
                false);
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"token\":\"fft\",\"name\":\"Fast Fourier transform\",\"category\":\"spectral\",\"arity\":1,"
                + "\"description\":\"Spectrum of a signal\",\"example\":\"signal:12 fft\",\"source\":\"MERLABCORE_RPN\","
                + "\"sideEffects\":false}";
        assertEquals(fft(), fromJson(json, OperationDTO.class));
        assertEquals(json, toJson(fft()));
    }

    @Test
    void registryPageRoundTripsAndIsValid() {
        PageDTO<OperationDTO> page = new PageDTO<>(List.of(fft(), plus(), kmeans()), 3, 0, 50);
        assertEquals(page, roundTrip(page, new TypeReference<PageDTO<OperationDTO>>() {
        }));
        assertValid(page);
    }

    @Test
    void symbolTokensAndAllSourcesAreAccepted() {
        for (String token : new String[] {"+", "-", "*", "/", "^", "sqrt", "ma.20", "swap"}) {
            assertValid(new OperationDTO(token, "op", "c", 0, null, null, "MERLABCORE_RPN", false));
        }
        for (String source : OperationDTO.SOURCE_PATTERN.split("\\|")) {
            assertValid(new OperationDTO("op", "op", "c", 0, null, null, source, true));
        }
    }

    @Test
    void tokenWithSpacesOrTooLongIsRejected() {
        assertEquals(Set.of("token"), violatedFields(new OperationDTO("f f", "n", "c", 1, null, null, "PLUGIN", false)));
        assertEquals(Set.of("token"),
                violatedFields(new OperationDTO("t".repeat(101), "n", "c", 1, null, null, "PLUGIN", false)));
    }

    @Test
    void requiredFieldsArityAndSourceAreChecked() {
        assertEquals(Set.of("token", "name", "category", "arity", "source"),
                violatedFields(new OperationDTO(null, "", " ", -1, null, null, "MATLAB", false)));
    }
}
