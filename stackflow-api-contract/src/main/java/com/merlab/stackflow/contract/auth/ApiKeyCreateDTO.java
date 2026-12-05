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
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api-keys}: asks for a new API key for the current user.
 *
 * <p>Example: {@code {"name":"trading-bot","expiresAt":"2027-06-30T00:00:00Z"}}</p>
 *
 * @param name      label chosen by the user to recognise the key, at most 100 characters
 * @param expiresAt expiry time as ISO-8601 text (UTC); optional, {@code null} means the key does not expire
 */
public record ApiKeyCreateDTO(
        @NotBlank @Size(max = 100) String name,
        String expiresAt) {
}
