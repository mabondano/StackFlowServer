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
package com.merlab.stackflow.contract.user;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.auth.Roles;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UserCreateDTOTest {

    private static final String PASSWORD = "ten-chars!";

    @Test
    void roundTripKeepsAllFields() {
        UserCreateDTO create = new UserCreateDTO("ana", "ana@example.org", PASSWORD, List.of(Roles.ANALYST));
        assertEquals(create, roundTrip(create, UserCreateDTO.class));
    }

    @Test
    void rolesAreOptional() {
        UserCreateDTO create = fromJson("{\"username\":\"ana\",\"email\":\"ana@example.org\",\"password\":\""
                + PASSWORD + "\"}", UserCreateDTO.class);
        assertEquals(null, create.roles());
        assertValid(create);
    }

    @Test
    void passwordNeedsAtLeastTenCharacters() {
        assertEquals(10, PASSWORD.length());
        assertValid(new UserCreateDTO("ana", "ana@example.org", PASSWORD, null));
        assertEquals(Set.of("password"), violatedFields(new UserCreateDTO("ana", "ana@example.org", "nine-char", null)));
        assertEquals(Set.of("password"),
                violatedFields(new UserCreateDTO("ana", "ana@example.org", "p".repeat(201), null)));
    }

    @Test
    void requiredFieldsAndRolesAreChecked() {
        assertEquals(Set.of("username", "email", "password"), violatedFields(new UserCreateDTO(null, null, null, null)));
        assertEquals(Set.of("email", "roles[0].<list element>"),
                violatedFields(new UserCreateDTO("ana", "not-an-email", PASSWORD, List.of("ROOT"))));
    }

    @Test
    void toStringHidesThePassword() {
        String text = new UserCreateDTO("ana", "ana@example.org", PASSWORD, null).toString();
        assertFalse(text.contains(PASSWORD));
        assertTrue(text.contains("ana@example.org"));
    }
}
