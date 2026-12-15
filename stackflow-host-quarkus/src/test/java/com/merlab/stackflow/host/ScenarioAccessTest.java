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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.pipeline.PipelineService;
import com.merlab.stackflow.scenario.SavedScenario;
import com.merlab.stackflow.scenario.ScenarioContent;
import com.merlab.stackflow.scenario.ScenarioManager;
import com.merlab.stackflow.scenario.WorkspaceService;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Who sees, changes and uses what in a project (GSM5.3, DISENO_GSM §8), with the owner, a member and a stranger. Every
 * test is rolled back.
 */
@QuarkusTest
class ScenarioAccessTest {

    private static final String OWNER = "access-owner";
    private static final String MEMBER = "access-member";
    private static final String STRANGER = "access-stranger";

    @Inject
    ScenarioManager scenarios;

    @Inject
    PipelineService pipelines;

    @Inject
    PipelineExecutor executor;

    @Inject
    ProjectService projects;

    @Inject
    WorkspaceService workspaces;

    @Inject
    DataManagerService data;

    @Inject
    UserDao users;

    @Inject
    EntityManager em;

    private long project;
    private long memberId;

    private void createAProject(PipelineStep... steps) {
        for (String name : List.of(OWNER, MEMBER, STRANGER)) {
            users.save(new Users(null, name, name + "@merlab.local", "x".repeat(60)));
        }
        memberId = users.findByUsername(MEMBER).getId();
        project = projects.create(OWNER, "Voice", null).getId();
        projects.addMember(OWNER, false, project, memberId);
        program(steps);
    }

    private void program(PipelineStep... steps) {
        pipelines.save(OWNER, false, project, new PipelineDefinition(List.of(steps)));
    }

    private String signal(String owner) {
        return data.save(owner, StackElement.signal(List.of(1.0, 2.0, 3.0, 4.0)), "signal:voice");
    }

    private static ScenarioContent content(Long projectId, String... refs) {
        return new ScenarioContent("Noisy voice", null, projectId, null,
                List.of(refs).stream().map(ref -> new ScenarioContent.Data(ref, null)).toList(), Map.of(), List.of());
    }

    private static PipelineStep rpn(String operation) {
        return PipelineStep.of(StepKind.RPN, operation);
    }

    @Test
    @TestTransaction
    void whoSeesAndChangesIt() {
        createAProject(rpn("norm"));
        long id = scenarios.create(MEMBER, false, content(project, signal(MEMBER))).id();
        long draft = scenarios.create(MEMBER, false, content(null)).id();
        assertEquals(List.of(id), scenarios.list(OWNER, false, 0, 10).stream().map(SavedScenario::id).toList());
        assertEquals(2, scenarios.count(MEMBER, false));
        assertEquals(0, scenarios.count(STRANGER, false));
        assertTrue(scenarios.isVisible(OWNER, false, id));
        assertFalse(scenarios.isVisible(OWNER, false, draft));
        assertFalse(scenarios.isVisible(STRANGER, false, id));
        assertTrue(workspaces.create(OWNER, false, "Voice", "SCENARIO", id, null).objectAvailable());
        assertThrows(ForbiddenException.class, () -> scenarios.update(OWNER, false, id, content(project)));
    }

    @Test
    @TestTransaction
    void aStrangerCannotCreateOneInTheProject() {
        createAProject(rpn("norm"));
        assertThrows(NotFoundException.class, () -> scenarios.create(STRANGER, false, content(project)));
    }

    @Test
    @TestTransaction
    void dataThatNobodyLendsIsRefused() {
        createAProject(rpn("norm"));
        String signal = signal(OWNER);
        assertThrows(ValidationFailedException.class, () -> scenarios.create(MEMBER, false, content(project, signal)));
    }

    /** The loan lasts as long as the owner of the data keeps it in the project. */
    @Test
    @TestTransaction
    void aScenarioLendsTheDataOfItsCreator() {
        createAProject(rpn("norm"));
        String signal = signal(OWNER);
        long lender = scenarios.create(OWNER, false, content(project, signal)).id();
        SavedScenario borrower = scenarios.create(MEMBER, false, content(project, signal));
        assertTrue(borrower.ready(), borrower.missing().toString());
        PipelineRunRequest run = new PipelineRunRequest(project, null, List.of(signal), Map.of(), List.of());
        assertEquals(1, executor.check(MEMBER, false, run).version());
        assertThrows(NotFoundException.class, () -> data.load(MEMBER, false, signal), "only to calculate");

        scenarios.update(OWNER, false, lender, content(null, signal)); // out of the project
        SavedScenario ended = scenarios.get(MEMBER, false, borrower.id());
        assertEquals(List.of(signal), ended.missing());
        assertFalse(ended.data().get(0).available());
        assertEquals(ended, scenarios.get(OWNER, false, borrower.id()), "the same for everybody");
        assertEquals(List.of(signal), executor.missing(MEMBER, false, pipelines.find(project, null), run).stream()
                .map(detail -> detail.field()).toList());
    }

    /** P4, and only the version in use. */
    @Test
    @TestTransaction
    void theProgramLendsTheDataOfTheOwner() {
        createAProject(rpn("norm"));
        String signal = signal(OWNER);
        program(PipelineStep.of(StepKind.LOAD, signal), rpn("norm"));
        SavedScenario scenario = scenarios.create(MEMBER, false, content(project));
        assertEquals(2, scenario.pipelineVersion());
        assertTrue(scenario.ready(), scenario.missing().toString());
        program(rpn("norm"));
        assertEquals(List.of(signal), scenarios.get(MEMBER, false, scenario.id()).missing());
    }

    /** P2: the signal and the scenario stay without an owner, and still work together. */
    @Test
    @TestTransaction
    void aDeletedUserStillLends() {
        createAProject(rpn("norm"));
        String signal = signal(MEMBER);
        long id = scenarios.create(MEMBER, false, content(project, signal)).id();
        em.flush();
        em.createNativeQuery("UPDATE signals SET user_id = NULL WHERE user_id = ?1").setParameter(1, memberId)
                .executeUpdate();
        em.createNativeQuery("UPDATE scenarios SET creator_id = NULL WHERE id = ?1").setParameter(1, id).executeUpdate();
        em.clear();
        assertTrue(scenarios.get(OWNER, false, id).ready());
        assertTrue(scenarios.create(OWNER, false, content(project, signal)).ready());
        scenarios.delete(OWNER, false, id);
        em.flush();
        assertEquals(1, scenarios.count(OWNER, false));
        assertEquals(List.of(signal), scenarios.list(OWNER, false, 0, 10).get(0).missing());
    }

    @Test
    @TestTransaction
    void whatIsMissing() {
        createAProject(rpn("cutoff lpf"));
        assertEquals(List.of("config.cutoff", "data"), scenarios.create(OWNER, false, content(project)).missing());
        assertEquals(List.of("projectId"), scenarios.create(OWNER, false, content(null, signal(OWNER))).missing());
        program();
        assertEquals(List.of("steps"), scenarios.create(OWNER, false, content(project)).missing());
    }
}
