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
package com.merlab.stackflow.storage.dao;

import com.merlab.stackflow.storage.entity.Users;
import java.util.List;
import java.util.Map;

/** Data access of {@link Users} (C2.1, translated from v1 {@code UserDaoLocal}). */
public interface UserDao {

    /** The user, or {@code null}. */
    Users findById(Long id);

    /** All users, ordered by id. */
    List<Users> findAll();

    /** Stores a new user (its roles in {@code user_roles} too); afterwards it has its id and {@code createdAt}. */
    void save(Users user);

    /** Stores the changes of a user, its roles included. */
    void update(Users user);

    /** Deletes the user and its rows in {@code user_roles}. */
    void delete(Users user);

    /** User name -> {@link Users#getSessionsFrom()}, without those that never changed it (FS6). */
    Map<String, Long> sessionsFrom();

    /** The user with this name, or {@code null}. */
    Users findByUsername(String username);

    /**
     * The user with this e-mail, or {@code null}. Added in C2.2 (not in v1): {@code users.email} is unique, and
     * {@code UserServiceBean} answers a duplicate with 409 instead of a database error.
     */
    Users findByEmail(String email);
}
