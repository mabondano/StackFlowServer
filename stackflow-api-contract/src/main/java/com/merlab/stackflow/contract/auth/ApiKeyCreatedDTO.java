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

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Response of {@code POST /api-keys}: the new key and its secret.
 *
 * <p>This is the only time the secret is returned; the client must store it. It is sent back as
 * {@code X-API-Key: <secret>}. {@link #toString()} hides the secret so it never ends up in a log.</p>
 *
 * <p>Example: {@code {"key":{"id":7,"name":"trading-bot","prefix":"sfk_3f9a","createdAt":"2026-12-05T12:00:00Z"},
 * "secret":"sfk_3f9a..."}}</p>
 *
 * @param key    the stored key, as later listed by {@code GET /api-keys}
 * @param secret the full secret, starting with {@code key.prefix}
 */
public record ApiKeyCreatedDTO(
        @NotNull @Valid ApiKeyDTO key,
        @NotBlank String secret) {

    @Override
    public String toString() {
        return "ApiKeyCreatedDTO[key=" + key + ", secret=***]";
    }
}
