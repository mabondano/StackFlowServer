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
package com.merlab.stackflow.contract.project;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.Test;

class ProjectDTOTest {

    private static ProjectDTO audio() {
        return new ProjectDTO(4L, "Audio filters", "FFT experiments", 1L, "2026-12-05T12:00:00Z");
    }

    @Test
    void roundTripKeepsAllFields() {
        assertEquals(audio(), roundTrip(audio(), ProjectDTO.class));
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"id\":4,\"name\":\"Audio filters\",\"description\":\"FFT experiments\",\"ownerId\":1,"
                + "\"createdAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(audio(), fromJson(json, ProjectDTO.class));
    }

    @Test
    void requestCarriesOnlyNameAndDescription() {
        ProjectDTO request = ProjectDTO.request("Trading", null);
        assertEquals("{\"name\":\"Trading\"}", toJson(request));
        assertEquals(request, fromJson("{\"name\":\"Trading\"}", ProjectDTO.class));
        assertValid(request);
    }

    @Test
    void nameIsRequiredAndBounded() {
        assertEquals(Set.of("name"), violatedFields(ProjectDTO.request(" ", null)));
        assertEquals(Set.of("name"), violatedFields(ProjectDTO.request("n".repeat(151), null)));
        assertValid(ProjectDTO.request("n".repeat(150), null));
    }

    @Test
    void idsMustBePositive() {
        assertEquals(Set.of("id", "ownerId"), violatedFields(new ProjectDTO(0L, "p", null, -1L, null)));
    }
}
