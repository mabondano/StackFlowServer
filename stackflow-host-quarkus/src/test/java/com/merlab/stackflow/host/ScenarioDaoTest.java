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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.ScenarioDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.ScenarioEntities;
import com.merlab.stackflow.storage.entity.ScenarioRuns;
import com.merlab.stackflow.storage.entity.Scenarios;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@code ScenarioDaoBean} (GSM5.1) on stackflowdb_test; every test is rolled back. */
@QuarkusTest
class ScenarioDaoTest {

    @Inject
    ScenarioDao scenarios;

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

    private Projects project(Users owner, Users... members) {
        Projects project = new Projects("Voice", null, owner);
        projects.save(project);
        project.getUsersList().addAll(List.of(members));
        projects.update(project);
        return project;
    }

    private Scenarios scenario(Users creator, Projects project, long signal) {
        Scenarios scenario = new Scenarios(creator, "Noisy voice");
        scenario.setProject(project);
        scenario.setPipelineVersion(project == null ? null : 1);
        scenario.addEntity("SIGNAL", signal, "input");
        scenarios.save(scenario);
        return scenario;
    }

    private void clear() {
        em.flush();
        em.clear();
    }

    private static List<String> refs(Scenarios scenario) {
        return scenario.getEntities().stream().map(ScenarioEntities::ref).toList();
    }

    @Test
    @TestTransaction
    void theDataListKeepsItsOrder() {
        Scenarios scenario = scenario(user("scenario-owner"), null, 12);
        scenario.setConfigJson("{\"cutoff\":0.2}");
        scenario.addEntity("DATASET", 3, null);
        scenario.addEntity("FILE", 7, null);
        scenarios.update(scenario);
        assertNotNull(scenario.getEntities().get(2).getId());
        clear();

        scenarios.lock(scenario.getId());
        Scenarios stored = scenarios.findById(scenario.getId());
        assertEquals(List.of("signal:12", "dataset:3", "file:7"), refs(stored));
        assertEquals("{\"cutoff\":0.2}", stored.getConfigJson());
        assertNotNull(stored.getCreatedAt());
        stored.getEntities().remove(1);
        stored.addEntity("SIGNAL", 12, "again");
        scenarios.update(stored);
        clear();
        stored = scenarios.findById(scenario.getId());
        assertEquals(List.of("signal:12", "file:7", "signal:12"), refs(stored));
        scenarios.delete(stored);
        clear();
        assertNull(scenarios.findById(scenario.getId()));
    }

    @Test
    @TestTransaction
    void whoFindsWhat() {
        Users owner = user("scenario-owner");
        Users member = user("scenario-member");
        Users stranger = user("scenario-stranger");
        Projects project = project(owner, member, user("scenario-second"));
        Scenarios shared = scenario(member, project, 12);
        Scenarios draft = scenario(member, null, 13);
        clear();

        assertEquals(List.of(shared, draft), scenarios.find(member.getId(), 0, 10));
        assertEquals(List.of(draft), scenarios.find(member.getId(), 1, 10));
        assertEquals(List.of(shared), scenarios.find(owner.getId(), 0, 10), "once, with two members");
        assertEquals(List.of(1L, 2L, 0L), List.of(scenarios.count(owner.getId()), scenarios.count(member.getId()),
                scenarios.count(stranger.getId())));
        assertTrue(scenarios.count(null) >= 2);

        assertTrue(scenarios.isKept(project.getId(), "SIGNAL", 12, "scenario-member"));
        assertFalse(scenarios.isKept(project.getId(), "SIGNAL", 12, "scenario-owner"), "only its owner keeps it");
        assertFalse(scenarios.isKept(project.getId(), "SIGNAL", 13, "scenario-member"), "not in the project");
        assertFalse(scenarios.isKept(project.getId(), "DATASET", 12, "scenario-member"));
        assertFalse(scenarios.isKept(project.getId(), "SIGNAL", 12, null));
    }

    @Test
    @TestTransaction
    void whatStaysAfterADeletion() {
        Users owner = user("scenario-owner");
        Users member = user("scenario-member");
        Projects project = project(owner, member);
        Scenarios shared = scenario(member, project, 12);
        Scenarios draft = scenario(member, null, 13);
        clear();

        scenarios.deleteWithoutProject(member.getId());
        projects.removeMember(member.getId());
        em.createNativeQuery("DELETE FROM users WHERE id = ?1").setParameter(1, member.getId()).executeUpdate();
        clear();
        assertNull(scenarios.findById(draft.getId()));
        assertNull(scenarios.findById(shared.getId()).getCreator());
        assertTrue(scenarios.isKept(project.getId(), "SIGNAL", 12, null));

        scenarios.leaveProject(project.getId());
        clear();
        Scenarios left = scenarios.findById(shared.getId());
        assertNull(left.getProject());
        assertNull(left.getPipelineVersion());
        assertEquals(List.of("signal:12"), refs(left));
    }

    @Test
    @TestTransaction
    void theRunsGoWithTheirScenario() {
        Users owner = user("scenario-owner");
        Scenarios scenario = scenario(owner, null, 12);
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        ScenarioRuns first = new ScenarioRuns(scenario, "job-1", owner, now);
        first.setProgram(99L, 3, "abc1234", "[]");
        first.setInputs("{}", "[]");
        scenarios.save(first);
        ScenarioRuns second = new ScenarioRuns(scenario, "job-2", owner, now);
        scenarios.save(second);
        clear();

        ScenarioRuns stored = scenarios.findRun(first.getId());
        assertEquals("RUNNING", stored.getStatus());
        assertEquals(now, stored.getStartedAt());
        assertNull(stored.getFinishedAt());
        stored.complete("[1]", "{\"mse\":0.1}", now.plusSeconds(5));
        scenarios.update(stored);
        clear();
        stored = scenarios.findRun(first.getId());
        assertEquals("COMPLETED 99 3 abc1234 [1]", stored.getStatus() + " " + stored.getProjectId() + " "
                + stored.getPipelineVersion() + " " + stored.getRevision() + " " + stored.getOutputsJson());
        assertEquals(now.plusSeconds(5), stored.getFinishedAt());
        assertEquals(List.of(second.getId(), first.getId()), scenarios.findRuns(scenario.getId(), 0, 5).stream()
                .map(ScenarioRuns::getId).toList());
        assertEquals(2, scenarios.countRuns(scenario.getId()));

        clear();
        scenarios.delete(scenarios.findById(scenario.getId()));
        clear();
        assertNull(scenarios.findRun(first.getId()));
    }
}
