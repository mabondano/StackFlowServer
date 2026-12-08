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
import java.util.List;

/**
 * Users of StackFlowServer (C2.2, translated from v1 {@code UserServiceLocal}). Passwords are stored only as BCrypt
 * hashes.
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
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if the user does not exist
     */
    Users getUserById(Long id);

    /** All users, ordered by id. */
    List<Users> listUsers();

    /** The user with this name, or {@code null}. */
    Users getUserByUsername(String username);

    /**
     * Changes a user. The name never changes; a new password (plain, in {@code passwordHash}) is hashed, an empty
     * one keeps the old hash.
     *
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if the user does not exist
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if the e-mail belongs to another user
     */
    Users updateUser(Users user);

    /** Deletes the user; an unknown id changes nothing (as in v1). */
    void deleteUser(Long id);

    /** The user if name and password match, otherwise {@code null}. */
    Users authenticate(String username, String rawPassword);
}
