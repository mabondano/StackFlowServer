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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.storage.bootstrap.AdminBootstrap.Action;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

/** {@link AdminBootstrapBean} with an in-memory {@link AdminAccountDao} (the real one is tested in the host). */
class AdminBootstrapBeanTest {

    private static final String PASSWORD = "Pa55-w0rd!";

    /** Users by name, their hashes and their roles. */
    static final class InMemoryDao implements AdminAccountDao {
        final Map<String, Long> ids = new HashMap<>();
        final Map<Long, String> hashes = new HashMap<>();
        final Map<Long, Set<String>> roles = new HashMap<>();

        @Override
        public boolean anyUserWithRole(String role) {
            return roles.values().stream().anyMatch(r -> r.contains(role));
        }

        @Override
        public Optional<Long> findUserId(String username) {
            return Optional.ofNullable(ids.get(username));
        }

        @Override
        public long createUser(String username, String email, String passwordHash) {
            long id = ids.size() + 1L;
            ids.put(username, id);
            hashes.put(id, passwordHash);
            return id;
        }

        @Override
        public void updatePasswordHash(long userId, String passwordHash) {
            hashes.put(userId, passwordHash);
        }

        @Override
        public void grantRole(long userId, String role) {
            roles.computeIfAbsent(userId, id -> new HashSet<>()).add(role);
        }
    }

    @Test
    void createsTheAdministratorWithABcryptHash() {
        InMemoryDao dao = new InMemoryDao();
        assertEquals(Action.CREATE, new AdminBootstrapBean(dao).bootstrap(PASSWORD));
        long id = dao.ids.get("admin");
        assertTrue(dao.hashes.get(id).startsWith("$2a$"));
        assertTrue(BCrypt.checkpw(PASSWORD, dao.hashes.get(id)));
        assertEquals(Set.of("ADMIN"), dao.roles.get(id));
    }

    @Test
    void promotesTheV1UserAdminAndReplacesItsPassword() {
        InMemoryDao dao = new InMemoryDao();
        long id = dao.createUser("admin", "admin@root.com", BCrypt.hashpw("old-v1-password", BCrypt.gensalt()));
        assertEquals(Action.PROMOTE_EXISTING, new AdminBootstrapBean(dao).bootstrap(PASSWORD));
        assertTrue(BCrypt.checkpw(PASSWORD, dao.hashes.get(id)));
        assertFalse(BCrypt.checkpw("old-v1-password", dao.hashes.get(id)));
        assertEquals(Set.of("ADMIN"), dao.roles.get(id));
    }

    @Test
    void theSecondStartChangesNothing() {
        InMemoryDao dao = new InMemoryDao();
        AdminBootstrapBean bean = new AdminBootstrapBean(dao);
        bean.bootstrap(PASSWORD);
        String hash = dao.hashes.get(dao.ids.get("admin"));
        assertEquals(Action.SKIP_ADMIN_EXISTS, bean.bootstrap("another-password"));
        assertEquals(hash, dao.hashes.get(dao.ids.get("admin")));
    }

    @Test
    void withoutPasswordNoUserIsCreated() {
        InMemoryDao dao = new InMemoryDao();
        assertEquals(Action.SKIP_NO_PASSWORD, new AdminBootstrapBean(dao).bootstrap(null));
        assertTrue(dao.ids.isEmpty());
    }
}
