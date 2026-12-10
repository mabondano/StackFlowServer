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

import com.merlab.stackflow.storage.entity.ApiKeys;
import com.merlab.stackflow.storage.entity.Users;
import java.util.List;
import java.util.Optional;

/**
 * API keys (C3.5, DISENO_REVISION_3 §14): a machine sends {@code X-API-Key: <secret>} instead of logging in and acts as
 * the user who owns the key, with the roles the user has now.
 */
public interface ApiKeyService {

    /**
     * Creates a key for a user.
     *
     * @param username  the logged-in user
     * @param name      label of the key
     * @param expiresAt ISO-8601 time (UTC), or {@code null} for a key that does not expire
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if {@code expiresAt} is not a time or
     *         lies in the past
     */
    CreatedApiKey create(String username, String name, String expiresAt);

    /** The keys of a user, ordered by id. */
    List<ApiKeys> list(String username);

    /**
     * Deletes a key; from then on it opens nothing.
     *
     * @param anyOwner {@code true} for an administrator, who may delete the keys of everybody
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is no such key, or if it belongs to
     *         someone else and {@code anyOwner} is {@code false} (the answer does not tell that it exists)
     */
    void delete(String username, long id, boolean anyOwner);

    /** The owner of a valid key (and notes the use of the key); empty for an unknown, deleted or expired key. */
    Optional<Users> authenticate(String secret);
}
