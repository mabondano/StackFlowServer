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

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class InfoDTOTest {

    private static InfoDTO currentInstallation() {
        return new InfoDTO("2.0.0-SNAPSHOT", "2026-12-05T10:15:00Z",
                Map.of("merlabcore", "UP", "pegasus", "NOT_INSTALLED", "modelforge", "NOT_INSTALLED"),
                Map.of("rpnOperations", 50L, "algorithms", 737L));
    }

    @Test
    void roundTripKeepsAllFields() {
        InfoDTO info = currentInstallation();
        assertEquals(info, roundTrip(info, InfoDTO.class));
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"version\":\"2.0.0\",\"engines\":{\"merlabcore\":\"UP\"},\"counts\":{\"algorithms\":737}}";
        assertEquals(new InfoDTO("2.0.0", null, Map.of("merlabcore", "UP"), Map.of("algorithms", 737L)),
                fromJson(json, InfoDTO.class));
    }

    @Test
    void buildTimeIsOptional() {
        assertFalse(toJson(new InfoDTO("2.0.0", null, Map.of(), Map.of())).contains("buildTime"));
    }

    @Test
    void currentInstallationIsValid() {
        assertValid(currentInstallation());
    }

    @Test
    void versionIsRequired() {
        assertEquals(Set.of("version"), violatedFields(new InfoDTO(" ", null, Map.of(), Map.of())));
    }

    @Test
    void engineStatusMustBeKnown() {
        Set<String> fields = violatedFields(new InfoDTO("2.0.0", null, Map.of("pegasus", "MISSING"), Map.of()));
        assertEquals(1, fields.size());
        assertEquals("engines", fields.iterator().next().substring(0, "engines".length()));
    }

    @Test
    void countsCannotBeNegative() {
        Set<String> fields = violatedFields(new InfoDTO("2.0.0", null, Map.of(), Map.of("algorithms", -1L)));
        assertEquals(1, fields.size());
        assertEquals("counts", fields.iterator().next().substring(0, "counts".length()));
    }
}
