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
package com.merlab.stackflow.contract.project;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * A member of a project (table {@code project_users}).
 *
 * <p>{@code GET /projects/{id}/members} returns a list of these; {@code POST /projects/{id}/members} takes
 * one with only {@code userId}; {@code DELETE /projects/{id}/members/{userId}} removes one. Only the owner
 * (or an ADMIN) may change the members.</p>
 *
 * <p>Example: {@code {"userId":3,"username":"ana"}}</p>
 *
 * @param userId   id of the member
 * @param username user name, filled in by the server in responses; ignored in a request
 */
public record ProjectMemberDTO(
        @NotNull @Positive Long userId,
        String username) {
}
