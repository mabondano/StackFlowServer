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
package com.merlab.stackflow.storage.bootstrap;

import java.util.Optional;

/**
 * Data access of the initial administrator (C1.7). Native SQL on {@code users}, {@code roles} and
 * {@code user_roles}: the entities arrive in C2.1, then this DAO can use them.
 */
public interface AdminAccountDao {

    /** Whether some user has the role {@code role}. */
    boolean anyUserWithRole(String role);

    /** Id of the user {@code username}. */
    Optional<Long> findUserId(String username);

    /** Creates a user and returns its id. */
    long createUser(String username, String email, String passwordHash);

    /** Replaces the password hash of a user. */
    void updatePasswordHash(long userId, String passwordHash);

    /** Gives the role {@code role} (it must exist, V003) to a user; no change if the user has it already. */
    void grantRole(long userId, String role);
}
