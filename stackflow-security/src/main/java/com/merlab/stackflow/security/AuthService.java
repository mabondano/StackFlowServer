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

import com.merlab.stackflow.storage.entity.Users;

/** Login with user name and password, and the user behind a token (C3.2, DISENO_REVISION_3 §14). */
public interface AuthService {

    /**
     * Checks the password and issues a token with the roles of the user.
     *
     * @throws com.merlab.stackflow.domain.error.UnauthorizedException (401) for a wrong name or password; the
     *         message does not say which
     */
    LoginResult login(String username, String password);

    /**
     * The user behind a token ({@code GET /auth/me}).
     *
     * @throws com.merlab.stackflow.domain.error.UnauthorizedException (401) if the token is missing, invalid or
     *         expired, or its user no longer exists
     */
    Users currentUser(String token);
}
