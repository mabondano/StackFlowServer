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

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;

/** {@link AdminAccountDao} with native SQL through the {@link EntityManager} (rule R4). */
@ApplicationScoped
public class AdminAccountDaoBean implements AdminAccountDao {

    @PersistenceContext
    EntityManager em;

    @Override
    public boolean anyUserWithRole(String role) {
        Number count = (Number) em.createNativeQuery("SELECT COUNT(*) FROM user_roles ur "
                + "JOIN roles r ON r.id = ur.role_id WHERE r.name = ?1")
                .setParameter(1, role)
                .getSingleResult();
        return count.longValue() > 0;
    }

    @Override
    public Optional<Long> findUserId(String username) {
        List<?> ids = em.createNativeQuery("SELECT id FROM users WHERE username = ?1")
                .setParameter(1, username)
                .getResultList();
        return ids.stream().findFirst().map(id -> ((Number) id).longValue());
    }

    @Override
    public long createUser(String username, String email, String passwordHash) {
        em.createNativeQuery("INSERT INTO users (username, email, password_hash) VALUES (?1, ?2, ?3)")
                .setParameter(1, username)
                .setParameter(2, email)
                .setParameter(3, passwordHash)
                .executeUpdate();
        return findUserId(username).orElseThrow();
    }

    @Override
    public void updatePasswordHash(long userId, String passwordHash) {
        em.createNativeQuery("UPDATE users SET password_hash = ?1 WHERE id = ?2")
                .setParameter(1, passwordHash)
                .setParameter(2, userId)
                .executeUpdate();
    }

    @Override
    public void grantRole(long userId, String role) {
        em.createNativeQuery("INSERT IGNORE INTO user_roles (user_id, role_id) "
                + "SELECT ?1, id FROM roles WHERE name = ?2")
                .setParameter(1, userId)
                .setParameter(2, role)
                .executeUpdate();
    }
}
