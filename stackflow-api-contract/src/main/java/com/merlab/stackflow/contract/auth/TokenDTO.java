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
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.util.List;

/**
 * Response of a successful {@code POST /auth/login}: the JWT and what it allows.
 *
 * <p>The client sends the token back as {@code Authorization: Bearer <token>}. {@link #toString()} shows
 * only the start of the token so it never ends up whole in a log.</p>
 *
 * <p>Example: {@code {"token":"eyJhbGciOi...","expiresAt":"2026-12-05T18:00:00Z","roles":["ANALYST"]}}</p>
 *
 * @param token     signed JWT
 * @param expiresAt expiry time as ISO-8601 text (UTC)
 * @param roles     roles of the user, see {@link Roles}; at least one
 */
public record TokenDTO(
        @NotBlank String token,
        @NotBlank String expiresAt,
        @NotEmpty List<@NotBlank @Pattern(regexp = Roles.PATTERN) String> roles) {

    @Override
    public String toString() {
        String shown = token == null || token.length() <= 8 ? "***" : token.substring(0, 8) + "...";
        return "TokenDTO[token=" + shown + ", expiresAt=" + expiresAt + ", roles=" + roles + "]";
    }
}
