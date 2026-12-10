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
import java.util.Collection;
import java.util.List;

/**
 * Users of StackFlowServer (C2.2, translated from v1 {@code UserServiceLocal}). Passwords are stored only as BCrypt
 * hashes. C2.3 adds the roles ({@link #registerUser(String, Users, Collection)}, {@link #assignRoles}) for {@code /users}.
 */
public interface UserService {

    /**
     * Registers a new user: checks that name and e-mail are free and hashes the password.
     *
     * @param user the new user; {@code passwordHash} carries the plain password, as in v1
     * @return the stored user, with its id
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if the name or the e-mail is taken
     */
    Users registerUser(Users user);

    /**
     * Like {@link #registerUser(Users)}, with these roles (C2.3, {@code POST /users}).
     *
     * @param by        name of the user who does it, for the history (C5.3; also in the methods below)
     * @param roleNames names of existing roles ({@code VIEWER}, {@code ANALYST}, {@code AUDITOR}, {@code ADMIN})
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) for an unknown role
     */
    Users registerUser(String by, Users user, Collection<String> roleNames);

    /**
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if the user does not exist
     */
    Users getUserById(Long id);

    /** All users, ordered by id. */
    List<Users> listUsers();

    /** The user with this name, or {@code null}. */
    Users getUserByUsername(String username);

    /**
     * Changes the e-mail, the password, or both. A {@code null} e-mail keeps the old one; a new password (plain, in
     * {@code passwordHash}) is hashed, an empty or {@code null} one keeps the old hash. The name and the roles never
     * change here.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if the user does not exist
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if the e-mail belongs to another user
     */
    Users updateUser(String by, Users user);

    /**
     * Replaces all roles of a user (C2.3, {@code PUT /users/{id}/roles}).
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if the user does not exist
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) for an unknown role
     */
    Users assignRoles(String by, Long id, Collection<String> roleNames);

    /**
     * Deletes the user with its API keys (C3.5), settings (C4.1) and memberships in projects (C4.2); an unknown id
     * changes nothing (as in v1).
     *
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if the user still owns projects
     */
    void deleteUser(String by, Long id);

    /** The user if name and password match, otherwise {@code null}. */
    Users authenticate(String username, String rawPassword);
}
