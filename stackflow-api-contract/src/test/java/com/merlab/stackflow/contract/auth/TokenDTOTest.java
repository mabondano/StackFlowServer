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

class TokenDTOTest {

    private static final String JWT = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJtZXJseSJ9.c2lnbmF0dXJl";

    private static TokenDTO token() {
        return new TokenDTO(JWT, "2026-12-05T18:00:00Z", List.of(Roles.ANALYST, Roles.AUDITOR));
    }

    @Test
    void roundTripKeepsAllFields() {
        assertEquals(token(), roundTrip(token(), TokenDTO.class));
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"token\":\"" + JWT + "\",\"expiresAt\":\"2026-12-05T18:00:00Z\","
                + "\"roles\":[\"ANALYST\",\"AUDITOR\"]}";
        assertEquals(token(), fromJson(json, TokenDTO.class));
    }

    @Test
    void everyRoleOfTheDesignIsAccepted() {
        assertValid(token());
        assertValid(new TokenDTO(JWT, "2026-12-05T18:00:00Z",
                List.of(Roles.VIEWER, Roles.ANALYST, Roles.AUDITOR, Roles.ADMIN)));
    }

    @Test
    void unknownOrProvisionalRoleIsRejected() {
        assertEquals(Set.of("roles[0].<list element>"),
                violatedFields(new TokenDTO(JWT, "2026-12-05T18:00:00Z", List.of("USER"))));
    }

    @Test
    void tokenExpiryAndAtLeastOneRoleAreRequired() {
        assertEquals(Set.of("token", "expiresAt", "roles"), violatedFields(new TokenDTO("", null, List.of())));
    }

    @Test
    void toStringDoesNotShowTheWholeToken() {
        String text = token().toString();
        assertFalse(text.contains(JWT));
        assertTrue(text.contains("ANALYST"));
    }
}
