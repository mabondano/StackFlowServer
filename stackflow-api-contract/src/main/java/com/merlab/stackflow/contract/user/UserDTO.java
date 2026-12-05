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
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * A user as returned by {@code GET /users} and {@code GET /users/{id}}. It never contains the password
 * or its hash.
 *
 * <p>Example: {@code {"id":3,"username":"ana","email":"ana@example.org","roles":["ANALYST"],
 * "createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id        user id
 * @param username  user name, unique, at most 100 characters
 * @param email     e-mail address, unique, at most 150 characters
 * @param roles     roles of the user, see {@link Roles}; at least one
 * @param createdAt creation time as ISO-8601 text
 */
public record UserDTO(
        @Positive long id,
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Email @Size(max = 150) String email,
        @NotEmpty List<@NotBlank @Pattern(regexp = Roles.PATTERN) String> roles,
        @NotBlank String createdAt) {
}
