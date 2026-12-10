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
package com.merlab.stackflow.adapter.jakarta.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.auth.ApiKeyCreatedDTO;
import com.merlab.stackflow.contract.auth.ApiKeyDTO;
import com.merlab.stackflow.security.CreatedApiKey;
import com.merlab.stackflow.storage.entity.ApiKeys;
import com.merlab.stackflow.storage.entity.Users;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link ApiKeyMapper} (C3.5). */
class ApiKeyMapperTest {

    @Test
    void timesAreIsoTextAndMissingOnesStayNull() {
        ApiKeys key = new ApiKeys(new Users(6L), "trading-bot", "sfk_3f9a", "a".repeat(64), null);
        key.setId(7L);
        key.setCreatedAt(Instant.parse("2026-12-10T12:00:00Z"));
        ApiKeyDTO dto = new ApiKeyDTO(7, "trading-bot", "sfk_3f9a", "2026-12-10T12:00:00Z", null, null);
        assertEquals(List.of(dto), ApiKeyMapper.toDTOs(List.of(key)));
        assertEquals(new ApiKeyCreatedDTO(dto, "sfk_3f9a-secret"),
                ApiKeyMapper.toCreatedDTO(new CreatedApiKey(key, "sfk_3f9a-secret")));
        key.setExpiresAt(Instant.parse("2027-06-30T00:00:00Z"));
        key.setLastUsedAt(Instant.parse("2026-12-10T12:30:00Z"));
        assertEquals("2027-06-30T00:00:00Z", ApiKeyMapper.toDTO(key).expiresAt());
        assertEquals("2026-12-10T12:30:00Z", ApiKeyMapper.toDTO(key).lastUsedAt());
    }
}
