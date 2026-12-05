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

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of {@code GET /auth/me}: the user behind the current token or API key.
 *
 * <p>Example: {@code {"id":1,"username":"merly","email":"merly@example.org","roles":["ADMIN"]}}</p>
 *
 * @param id       user id
 * @param username user name
 * @param email    e-mail address
 * @param roles    roles of the user, see {@link Roles}; at least one
 */
public record MeDTO(
        @Positive long id,
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Email @Size(max = 150) String email,
        @NotEmpty List<@NotBlank @Pattern(regexp = Roles.PATTERN) String> roles) {
}
