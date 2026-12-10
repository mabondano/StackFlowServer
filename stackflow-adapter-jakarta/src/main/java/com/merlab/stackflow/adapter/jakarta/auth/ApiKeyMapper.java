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

import com.merlab.stackflow.contract.auth.ApiKeyCreatedDTO;
import com.merlab.stackflow.contract.auth.ApiKeyDTO;
import com.merlab.stackflow.security.CreatedApiKey;
import com.merlab.stackflow.storage.entity.ApiKeys;
import java.time.Instant;
import java.util.List;

/** The entity {@link ApiKeys} → the DTOs of {@code /api-keys} (C3.5). Pure Java (R8). The hash never leaves. */
public final class ApiKeyMapper {

    private ApiKeyMapper() {
    }

    public static ApiKeyDTO toDTO(ApiKeys key) {
        return new ApiKeyDTO(key.getId(), key.getName(), key.getPrefix(), text(key.getCreatedAt()),
                text(key.getExpiresAt()), text(key.getLastUsedAt()));
    }

    public static List<ApiKeyDTO> toDTOs(List<ApiKeys> keys) {
        return keys.stream().map(ApiKeyMapper::toDTO).toList();
    }

    public static ApiKeyCreatedDTO toCreatedDTO(CreatedApiKey created) {
        return new ApiKeyCreatedDTO(toDTO(created.key()), created.secret());
    }

    private static String text(Instant time) {
        return time == null ? null : time.toString();
    }
}
