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

class UserUpdateDTOTest {

    @Test
    void roundTripKeepsAllFields() {
        UserUpdateDTO update = new UserUpdateDTO("ana.new@example.org", "new-password");
        assertEquals(update, roundTrip(update, UserUpdateDTO.class));
    }

    @Test
    void fieldsLeftOutAreNotSent() {
        UserUpdateDTO update = fromJson("{\"email\":\"ana.new@example.org\"}", UserUpdateDTO.class);
        assertEquals(new UserUpdateDTO("ana.new@example.org", null), update);
        assertEquals("{\"email\":\"ana.new@example.org\"}", toJson(update));
        assertValid(update);
    }

    @Test
    void newValuesFollowTheCreationRules() {
        assertEquals(Set.of("email", "password"), violatedFields(new UserUpdateDTO("bad", "short")));
    }

    @Test
    void toStringHidesThePassword() {
        assertFalse(new UserUpdateDTO(null, "new-password").toString().contains("new-password"));
    }
}
