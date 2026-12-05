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
package com.merlab.stackflow.contract.auth;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MeDTOTest {

    private static MeDTO me() {
        return new MeDTO(1, "merly", "merly@example.org", List.of(Roles.ADMIN));
    }

    @Test
    void roundTripKeepsAllFields() {
        assertEquals(me(), roundTrip(me(), MeDTO.class));
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"id\":1,\"username\":\"merly\",\"email\":\"merly@example.org\",\"roles\":[\"ADMIN\"]}";
        assertEquals(me(), fromJson(json, MeDTO.class));
    }

    @Test
    void currentUserIsValid() {
        assertValid(me());
    }

    @Test
    void invalidEmailIsRejected() {
        assertEquals(Set.of("email"), violatedFields(new MeDTO(1, "merly", "not-an-email", List.of(Roles.VIEWER))));
    }

    @Test
    void idMustBePositiveAndFieldsAreRequired() {
        assertEquals(Set.of("id", "username", "email", "roles"), violatedFields(new MeDTO(0, "", "", List.of())));
    }

    @Test
    void unknownRoleIsRejected() {
        assertEquals(Set.of("roles[1].<list element>"),
                violatedFields(new MeDTO(1, "merly", "merly@example.org", List.of(Roles.VIEWER, "ROOT"))));
    }
}
