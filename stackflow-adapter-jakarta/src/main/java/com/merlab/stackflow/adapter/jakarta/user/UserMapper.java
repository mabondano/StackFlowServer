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
package com.merlab.stackflow.adapter.jakarta.user;

import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.user.UserCreateDTO;
import com.merlab.stackflow.contract.user.UserDTO;
import com.merlab.stackflow.contract.user.UserUpdateDTO;
import com.merlab.stackflow.storage.entity.Users;
import java.util.List;

/**
 * {@code UserDTO} and the request DTOs of {@code /users} ↔ the entity {@link Users} (C2.3). Pure Java (R8). The
 * password goes into {@code passwordHash} in plain text, as in v1: {@code UserServiceBean} hashes it before it is
 * stored. A {@code UserDTO} never carries the password or its hash.
 */
public final class UserMapper {

    private UserMapper() {
    }

    /** The user for the API: roles sorted by name, {@code createdAt} as ISO-8601 text. */
    public static UserDTO toDTO(Users user) {
        List<String> roles = user.getRolesList().stream()
                .map(com.merlab.stackflow.storage.entity.Roles::getName)
                .sorted()
                .toList();
        return new UserDTO(user.getId(), user.getUsername(), user.getEmail(), roles,
                user.getCreatedAt() == null ? null : user.getCreatedAt().toString());
    }

    public static List<UserDTO> toDTOs(List<Users> users) {
        return users.stream().map(UserMapper::toDTO).toList();
    }

    /** A new user; the password is still plain text. */
    public static Users toEntity(UserCreateDTO dto) {
        return new Users(null, dto.username(), dto.email(), dto.password());
    }

    /** The roles of a new user: {@link Roles#VIEWER} when the request gives none (contract {@code UserCreateDTO}). */
    public static List<String> roleNames(UserCreateDTO dto) {
        return dto.roles() == null || dto.roles().isEmpty() ? List.of(Roles.VIEWER) : dto.roles();
    }

    /** The changes of a user: a field left out stays {@code null}, which means "not changed". */
    public static Users toEntity(long id, UserUpdateDTO dto) {
        return new Users(id, null, dto.email(), dto.password());
    }
}
