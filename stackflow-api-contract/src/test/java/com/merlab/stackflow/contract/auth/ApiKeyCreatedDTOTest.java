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
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class ApiKeyCreatedDTOTest {

    private static final String SECRET = "sfk_3f9a0c1d2e3f4a5b6c7d8e9f";

    private static ApiKeyCreatedDTO created() {
        return new ApiKeyCreatedDTO(ApiKeyDTOTest.tradingBotKey(), SECRET);
    }

    @Test
    void roundTripKeepsKeyAndSecret() {
        assertEquals(created(), roundTrip(created(), ApiKeyCreatedDTO.class));
    }

    @Test
    void jsonHasTheKeyNestedAndTheSecret() {
        String json = toJson(created());
        assertTrue(json.startsWith("{\"key\":{\"id\":7,"));
        assertTrue(json.endsWith("\"secret\":\"" + SECRET + "\"}"));
    }

    @Test
    void keyIsValidatedInCascade() {
        assertValid(created());
        ApiKeyDTO broken = new ApiKeyDTO(7, "", "sfk_3f9a", "2026-12-05T12:00:00Z", null, null);
        assertEquals(Set.of("key.name"), violatedFields(new ApiKeyCreatedDTO(broken, SECRET)));
    }

    @Test
    void keyAndSecretAreRequired() {
        assertEquals(Set.of("key", "secret"), violatedFields(new ApiKeyCreatedDTO(null, "")));
    }

    @Test
    void toStringHidesTheSecret() {
        String text = created().toString();
        assertFalse(text.contains(SECRET));
        assertTrue(text.contains("trading-bot"));
    }
}
