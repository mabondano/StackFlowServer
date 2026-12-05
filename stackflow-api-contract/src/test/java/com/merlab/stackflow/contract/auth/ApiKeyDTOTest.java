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

class ApiKeyDTOTest {

    static ApiKeyDTO tradingBotKey() {
        return new ApiKeyDTO(7, "trading-bot", "sfk_3f9a", "2026-12-05T12:00:00Z", null, "2026-12-05T12:30:00Z");
    }

    @Test
    void roundTripKeepsAllFields() {
        assertEquals(tradingBotKey(), roundTrip(tradingBotKey(), ApiKeyDTO.class));
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"id\":7,\"name\":\"trading-bot\",\"prefix\":\"sfk_3f9a\","
                + "\"createdAt\":\"2026-12-05T12:00:00Z\",\"lastUsedAt\":\"2026-12-05T12:30:00Z\"}";
        assertEquals(tradingBotKey(), fromJson(json, ApiKeyDTO.class));
    }

    @Test
    void hasNoSecretField() {
        assertFalse(toJson(tradingBotKey()).contains("secret"));
    }

    @Test
    void keyIsValidAndRequiredFieldsAreChecked() {
        assertValid(tradingBotKey());
        assertEquals(Set.of("id", "name", "prefix", "createdAt"),
                violatedFields(new ApiKeyDTO(0, "", "", null, null, null)));
        assertEquals(Set.of("prefix"),
                violatedFields(new ApiKeyDTO(7, "k", "p".repeat(17), "2026-12-05T12:00:00Z", null, null)));
    }
}
