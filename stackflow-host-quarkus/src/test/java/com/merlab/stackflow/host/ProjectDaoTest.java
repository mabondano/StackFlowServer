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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Projects;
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
 * {@code ProjectDaoBean} (C4.2) on stackflowdb_test. Every test runs in a transaction that is rolled back: nothing stays
 * in the database.
 */
@QuarkusTest
class ProjectDaoTest {

    @Inject
    ProjectDao projects;

    @Inject
    UserDao users;

    @Inject
    EntityManager em;

    private Users user(String name) {
        Users user = new Users(null, name, name + "@merlab.local", "x".repeat(60));
        users.save(user);
        return user;
    }

    private Projects project(Users owner) {
        Projects project = new Projects("Audio filters", "FFT experiments", owner);
        projects.save(project);
        return project;
    }

    @Test
    @TestTransaction
    void aProjectIsStoredChangedAndDeletedWithItsMembers() {
        Users owner = user("dao-owner");
        Users member = user("dao-member");
        Projects project = project(owner);
        assertTrue(Duration.between(project.getCreatedAt(), Instant.now()).abs().toMinutes() < 2, "createdAt in UTC");
        assertTrue(projects.findAll().contains(project));

        project.setName("Audio filters 2");
        project.getUsersList().add(member);
        projects.update(project);
        em.flush();
        em.clear();
        Projects stored = projects.findById(project.getId());
        assertEquals("Audio filters 2", stored.getName());
        assertEquals("FFT experiments", stored.getDescription());
        assertEquals(owner, stored.getOwner());
        assertEquals(List.of(member), stored.getUsersList());

        projects.delete(stored);
        em.flush();
        assertNull(projects.findById(project.getId()));
    }

    @Test
    @TestTransaction
    void theChecksBeforeDeletingAUserOrAProject() {
        Users owner = user("dao-owner");
        Users member = user("dao-member");
        Projects project = project(owner);
        project.getUsersList().add(member);
        em.flush();
        assertEquals(1, projects.countByOwner(owner.getId()));
        assertEquals(0, projects.countByOwner(member.getId()));
        assertEquals(List.of(project), projects.findByOwnerOrMember(owner.getId()));
        assertEquals(List.of(project), projects.findByOwnerOrMember(member.getId()));
        assertEquals(List.of(), projects.findByOwnerOrMember(user("dao-stranger").getId()));

        projects.removeMember(member.getId());
        em.clear();
        assertEquals(List.of(), projects.findById(project.getId()).getUsersList());

        assertFalse(projects.hasSignals(project.getId()));
        em.createNativeQuery("INSERT INTO signals (name, project_id) VALUES ('dao-signal', ?1)")
                .setParameter(1, project.getId()).executeUpdate();
        assertTrue(projects.hasSignals(project.getId()));
    }
}
