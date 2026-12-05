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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * An API key as listed by {@code GET /api-keys}. It never contains the secret: the server keeps only its
 * SHA-256 hash (step C3.5), and the secret is shown once, in {@link ApiKeyCreatedDTO}.
 *
 * <p>Example: {@code {"id":7,"name":"trading-bot","prefix":"sfk_3f9a","createdAt":"2026-12-05T12:00:00Z",
 * "lastUsedAt":"2026-12-05T12:30:00Z"}}</p>
 *
 * @param id         key id, used by {@code DELETE /api-keys/{id}}
 * @param name       label given at creation
 * @param prefix     first characters of the secret, so the user can tell keys apart
 * @param createdAt  creation time as ISO-8601 text
 * @param expiresAt  expiry time as ISO-8601 text; {@code null} if the key does not expire
 * @param lastUsedAt last time the key authenticated a request; {@code null} if never used
 */
public record ApiKeyDTO(
        @Positive long id,
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 16) String prefix,
        @NotBlank String createdAt,
        String expiresAt,
        String lastUsedAt) {
}
