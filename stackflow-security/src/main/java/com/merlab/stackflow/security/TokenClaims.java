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
package com.merlab.stackflow.security;

import java.time.Instant;
import java.util.List;

/**
 * What a valid login token says (C3.1).
 *
 * @param username  user name (claim {@code sub})
 * @param roles     roles of the user when the token was issued (claim {@code roles})
 * @param expiresAt end of validity (claim {@code exp})
 * @param session   the login it comes from
 */
public record TokenClaims(String username, List<String> roles, Instant expiresAt, LoginSession session) {

    public TokenClaims {
        roles = List.copyOf(roles);
    }
}
