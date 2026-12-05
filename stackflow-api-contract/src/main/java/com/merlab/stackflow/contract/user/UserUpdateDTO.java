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

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PUT /users/{id}} (ADMIN): changes the e-mail address, the password, or both.
 *
 * <p>A field left out ({@code null}) is not changed. The user name cannot be changed, and roles are
 * changed with {@link RoleAssignmentDTO}. {@link #toString()} hides the password.</p>
 *
 * <p>Example: {@code {"email":"ana.new@example.org"}}</p>
 *
 * @param email    new e-mail address; optional
 * @param password new password, {@value UserCreateDTO#MIN_PASSWORD_LENGTH} to 200 characters; optional
 */
public record UserUpdateDTO(
        @Email @Size(max = 150) String email,
        @Size(min = UserCreateDTO.MIN_PASSWORD_LENGTH, max = 200) String password) {

    @Override
    public String toString() {
        return "UserUpdateDTO[email=" + email + ", password=" + (password == null ? "null" : "***") + "]";
    }
}
