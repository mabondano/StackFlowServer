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
package com.merlab.stackflow.contract.user;

import com.merlab.stackflow.contract.auth.Roles;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of {@code POST /users} (ADMIN).
 *
 * <p>The password needs at least {@value #MIN_PASSWORD_LENGTH} characters. {@code roles} is optional:
 * without it the user gets {@link Roles#VIEWER}. {@link #toString()} hides the password.</p>
 *
 * <p>Example: {@code {"username":"ana","email":"ana@example.org","password":"...","roles":["ANALYST"]}}</p>
 *
 * @param username user name, unique, at most 100 characters
 * @param email    e-mail address, unique, at most 150 characters
 * @param password initial password, {@value #MIN_PASSWORD_LENGTH} to 200 characters
 * @param roles    initial roles, see {@link Roles}; optional
 */
public record UserCreateDTO(
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = MIN_PASSWORD_LENGTH, max = 200) String password,
        List<@NotBlank @Pattern(regexp = Roles.PATTERN) String> roles) {

    /** Shortest password accepted when a user is created or changes the password. */
    public static final int MIN_PASSWORD_LENGTH = 10;

    @Override
    public String toString() {
        return "UserCreateDTO[username=" + username + ", email=" + email + ", password=***, roles=" + roles + "]";
    }
}
