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

class LoginDTOTest {

    @Test
    void readsTheDocumentedJsonShape() {
        assertEquals(new LoginDTO("merly", "secret-pass"),
                fromJson("{\"username\":\"merly\",\"password\":\"secret-pass\"}", LoginDTO.class));
    }

    @Test
    void roundTripKeepsBothFields() {
        LoginDTO login = new LoginDTO("merly", "secret-pass");
        assertEquals(login, roundTrip(login, LoginDTO.class));
    }

    @Test
    void shortPasswordIsAcceptedAtLogin() {
        // The ">= 10 characters" rule belongs to user creation; a wrong password at login is a 401.
        assertValid(new LoginDTO("merly", "x"));
    }

    @Test
    void usernameAndPasswordAreRequired() {
        assertEquals(Set.of("username", "password"), violatedFields(new LoginDTO(" ", "")));
        assertEquals(Set.of("username", "password"), violatedFields(new LoginDTO(null, null)));
    }

    @Test
    void lengthsAreBounded() {
        assertEquals(Set.of("username", "password"),
                violatedFields(new LoginDTO("u".repeat(101), "p".repeat(201))));
        assertValid(new LoginDTO("u".repeat(100), "p".repeat(200)));
    }

    @Test
    void toStringHidesThePassword() {
        String text = new LoginDTO("merly", "secret-pass").toString();
        assertTrue(text.contains("merly"));
        assertFalse(text.contains("secret-pass"));
    }
}
