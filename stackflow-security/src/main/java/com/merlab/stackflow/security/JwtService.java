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

import java.util.Collection;
import java.util.Optional;

/** Login tokens (C3.1): issued by {@code POST /auth/login} (C3.2), checked by the {@code AuthFilter} (C3.3). */
public interface JwtService {

    /**
     * A token of this login, new or renewed (FS6).
     *
     * @throws IllegalArgumentException if the login is too old, see {@value JwtServiceBean#LONGEST_KEY}
     * @throws IllegalStateException if {@value JwtServiceBean#SECRET_KEY} is missing or too short
     */
    IssuedToken issue(String username, Collection<String> roles, LoginSession session);

    /**
     * The claims of a valid token; empty if it is malformed, forged, expired or from before the last
     * change of the password.
     *
     * @throws IllegalStateException if {@value JwtServiceBean#SECRET_KEY} is missing or too short
     */
    Optional<TokenClaims> verify(String token);
}
