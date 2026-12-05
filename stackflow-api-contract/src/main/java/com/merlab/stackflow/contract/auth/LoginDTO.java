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
 * Body of {@code POST /auth/login}.
 *
 * <p>The password length rule (at least 10 characters) applies when a user is created, not here: a login
 * with a wrong password is answered with 401, not with a validation error. {@link #toString()} hides the
 * password so it never ends up in a log.</p>
 *
 * <p>Example: {@code {"username":"merly","password":"..."}}</p>
 *
 * @param username user name (as stored in {@code users.username}, at most 100 characters)
 * @param password password in clear text; only sent over HTTPS in production
 */
public record LoginDTO(
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Size(max = 200) String password) {

    @Override
    public String toString() {
        return "LoginDTO[username=" + username + ", password=***]";
    }
}
