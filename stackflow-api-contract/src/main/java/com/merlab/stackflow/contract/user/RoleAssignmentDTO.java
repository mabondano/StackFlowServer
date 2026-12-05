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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.util.Set;

/**
 * Body of {@code PUT /users/{id}/roles} (ADMIN): the complete new set of roles of the user, replacing the
 * old one.
 *
 * <p>Example: {@code {"roles":["ANALYST","AUDITOR"]}}</p>
 *
 * @param roles new roles, see {@link Roles}; at least one, no duplicates
 */
public record RoleAssignmentDTO(
        @NotEmpty Set<@NotBlank @Pattern(regexp = Roles.PATTERN) String> roles) {
}
