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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.dao.WorkspaceDao;
import com.merlab.stackflow.storage.entity.Users;
import com.merlab.stackflow.storage.entity.Workspaces;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@code WorkspaceDaoBean} (GSM4.1) on stackflowdb_test; every test is rolled back. */
@QuarkusTest
class WorkspaceDaoTest {

    @Inject
    WorkspaceDao workspaces;

    @Inject
    UserDao users;

    @Inject
    EntityManager em;

    private Users user(String name) {
        Users user = new Users(null, name, name + "@merlab.local", "x".repeat(60));
        users.save(user);
        return user;
    }

    private Workspaces workspace(Users user, String name, String uiState) {
        Workspaces workspace = new Workspaces(user, name, "PROJECT", 4, uiState);
        workspaces.save(workspace);
        return workspace;
    }

    private void clear() {
        em.flush();
        em.clear();
    }

    @Test
    @TestTransaction
    void itIsStoredChangedAndDeleted() {
        Users owner = user("workspace-owner");
        String screen = "{\"text\":\"" + "ñ".repeat(100_000) + "\"}";
        Workspaces first = workspace(owner, "Audio development", screen);
        Workspaces second = workspace(owner, "Audio review", null);
        workspace(user("workspace-other"), "Other", null);
        assertTrue(Duration.between(first.getCreatedAt(), Instant.now()).abs().toMinutes() < 2, "createdAt in UTC");
        assertEquals(first.getCreatedAt(), first.getUpdatedAt());
        clear();

        assertEquals(List.of(first, second), workspaces.findByUser(owner.getId()), "both open the same object");
        assertTrue(workspaces.findAll().size() >= 3);
        Workspaces stored = workspaces.findById(first.getId());
        assertEquals(screen, stored.getUiStateJson());
        Instant later = first.getCreatedAt().plusSeconds(60);
        stored.change("EURUSD", "SCENARIO", 5, null, later);
        workspaces.update(stored);
        clear();

        Workspaces changed = workspaces.findById(first.getId());
        assertEquals("EURUSD SCENARIO 5 null", changed.getName() + " " + changed.getObjectType() + " "
                + changed.getObjectId() + " " + changed.getUiStateJson());
        assertEquals(first.getCreatedAt(), changed.getCreatedAt());
        assertEquals(later, changed.getUpdatedAt());
        workspaces.delete(changed);
        clear();
        assertNull(workspaces.findById(first.getId()));
    }

    @Test
    @TestTransaction
    void aUserTakesTheWorkspacesAway() {
        Users owner = user("workspace-owner");
        Workspaces workspace = workspace(owner, "Audio development", null);
        clear();
        em.createNativeQuery("DELETE FROM users WHERE id = ?1").setParameter(1, owner.getId()).executeUpdate();
        assertNull(workspaces.findById(workspace.getId()));
    }
}
