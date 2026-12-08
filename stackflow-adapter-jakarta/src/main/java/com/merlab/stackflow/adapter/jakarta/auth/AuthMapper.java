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

import com.merlab.stackflow.contract.auth.MeDTO;
import com.merlab.stackflow.contract.auth.TokenDTO;
import com.merlab.stackflow.security.LoginResult;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import java.util.List;

/**
 * {@code TokenDTO}, {@code MeDTO} and the {@code Authorization} header of {@code /auth} (C3.2). Pure Java (R8).
 */
public final class AuthMapper {

    /** Prefix of a token in the {@code Authorization} header. */
    public static final String BEARER = "Bearer ";

    private AuthMapper() {
    }

    /** The answer of a login: token, expiry as ISO-8601 text (UTC), roles sorted by name. */
    public static TokenDTO toToken(LoginResult result) {
        return new TokenDTO(result.token().token(), result.token().expiresAt().toString(), roles(result.user()));
    }

    /** The user behind a token, roles sorted by name. */
    public static MeDTO toMe(Users user) {
        return new MeDTO(user.getId(), user.getUsername(), user.getEmail(), roles(user));
    }

    /**
     * The token of an {@code Authorization: Bearer <token>} header ("Bearer" in any case).
     *
     * @return the token, or {@code null} without a header, with another scheme or with an empty token
     */
    public static String bearerToken(String authorization) {
        if (authorization == null || authorization.length() <= BEARER.length()
                || !authorization.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            return null;
        }
        String token = authorization.substring(BEARER.length()).trim();
        return token.isEmpty() ? null : token;
    }

    private static List<String> roles(Users user) {
        return user.getRolesList().stream().map(Roles::getName).sorted().toList();
    }
}
