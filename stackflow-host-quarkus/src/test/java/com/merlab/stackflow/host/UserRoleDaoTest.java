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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.storage.dao.RoleDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@code UserDaoBean} and {@code RoleDaoBean} (C2.1) on stackflowdb_test. Every test runs in a transaction that is
 * rolled back: nothing stays in the database.
 */
@QuarkusTest
class UserRoleDaoTest {

    private static final String HASH = "$2a$10$7EqJtq98hPqEX7fNZaFWoO5uS0n8wZHbGqvR1sQ0Cq6CyM7Lk8D2K";

    @Inject
    UserDao users;

    @Inject
    RoleDao roles;

    @Inject
    EntityManager em;

    private Users newUser(String username, String... roleNames) {
        Users user = new Users(null, username, username + "@merlab.local", HASH);
        for (String name : roleNames) {
            user.getRolesList().add(roles.findByName(name));
        }
        users.save(user);
        em.flush();
        em.clear();
        return user;
    }

    @Test
    void theFourRolesOfAnnexA5() {
        assertEquals(List.of("ADMIN", "ANALYST", "AUDITOR", "VIEWER"),
                roles.findAll().stream().map(Roles::getName).toList());
        assertEquals("ANALYST", roles.findById(roles.findByName("ANALYST").getId()).getName());
        assertNull(roles.findByName("ROLE_SUPERADMIN"));
    }

    @Test
    @TestTransaction
    void aRoleCanBeCreatedChangedAndDeleted() {
        Roles role = new Roles(null, "TEST_ROLE");
        roles.create(role);
        assertNotNull(role.getId());
        role.setDescription("only for this test");
        roles.update(role);
        em.flush();
        em.clear();
        assertEquals("only for this test", roles.findByName("TEST_ROLE").getDescription());
        roles.delete(roles.findByName("TEST_ROLE"));
        em.flush();
        assertNull(roles.findByName("TEST_ROLE"));
    }

    @Test
    @TestTransaction
    void aSavedUserHasItsIdRolesAndCreationTime() {
        Users saved = newUser("grace", "ANALYST", "AUDITOR");
        assertNotNull(saved.getId());
        Users found = users.findByUsername("grace");
        assertEquals(saved.getId(), found.getId());
        assertEquals("grace@merlab.local", found.getEmail());
        assertEquals(HASH, found.getPasswordHash());
        assertNotNull(found.getCreatedAt(), "set by the database");
        // C2.3: the database runs in local time; the session works in UTC, so createdAt is the real instant
        assertTrue(Duration.between(found.getCreatedAt(), Instant.now()).abs().toMinutes() < 2,
                "createdAt " + found.getCreatedAt() + " is now");
        assertEquals(List.of("ANALYST", "AUDITOR"),
                found.getRolesList().stream().map(Roles::getName).sorted().toList());
        assertTrue(users.findAll().contains(found));
        assertEquals(saved.getId(), users.findById(saved.getId()).getId());
    }

    @Test
    @TestTransaction
    void updateChangesTheEmailAndTheRoles() {
        Users user = users.findByUsername(newUser("ada", "VIEWER").getUsername());
        user.setEmail("ada.lovelace@merlab.local");
        user.getRolesList().clear();
        user.getRolesList().add(roles.findByName("ANALYST"));
        users.update(user);
        em.flush();
        em.clear();
        Users found = users.findByUsername("ada");
        assertEquals("ada.lovelace@merlab.local", found.getEmail());
        assertEquals(List.of("ANALYST"), found.getRolesList().stream().map(Roles::getName).toList());
    }

    @Test
    @TestTransaction
    void deleteRemovesTheUserAndItsRoles() {
        Users user = newUser("linus", "VIEWER");
        users.delete(users.findById(user.getId()));
        em.flush();
        assertNull(users.findById(user.getId()));
        Number rows = (Number) em.createNativeQuery("SELECT COUNT(*) FROM user_roles WHERE user_id = ?1")
                .setParameter(1, user.getId()).getSingleResult();
        assertEquals(0, rows.intValue());
    }

    @Test
    void unknownUsersAndRolesAreNull() {
        assertNull(users.findByUsername("nobody"));
        assertNull(users.findById(999_999_999L));
        assertNull(roles.findById(999_999_999L));
    }
}
