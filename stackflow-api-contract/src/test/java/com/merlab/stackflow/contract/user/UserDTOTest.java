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

class UserDTOTest {

    private static UserDTO ana() {
        return new UserDTO(3, "ana", "ana@example.org", List.of(Roles.ANALYST), "2026-12-05T12:00:00Z");
    }

    @Test
    void roundTripKeepsAllFields() {
        assertEquals(ana(), roundTrip(ana(), UserDTO.class));
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"id\":3,\"username\":\"ana\",\"email\":\"ana@example.org\",\"roles\":[\"ANALYST\"],"
                + "\"createdAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(ana(), fromJson(json, UserDTO.class));
    }

    @Test
    void hasNoPasswordField() {
        String json = toJson(ana()).toLowerCase();
        assertFalse(json.contains("password"));
        assertFalse(json.contains("hash"));
    }

    @Test
    void userIsValidAndFieldsAreChecked() {
        assertValid(ana());
        assertEquals(Set.of("id", "username", "email", "roles", "createdAt"),
                violatedFields(new UserDTO(0, "", "no-email", List.of(), null)));
        assertEquals(Set.of("roles[0].<list element>"),
                violatedFields(new UserDTO(3, "ana", "ana@example.org", List.of("USER"), "2026-12-05T12:00:00Z")));
    }
}
