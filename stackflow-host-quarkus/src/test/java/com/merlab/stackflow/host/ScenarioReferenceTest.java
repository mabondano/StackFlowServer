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
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.pipeline.PipelineOutcome;
import com.merlab.stackflow.pipeline.PipelineRun;
import com.merlab.stackflow.pipeline.PipelineService;
import com.merlab.stackflow.scenario.Comparison;
import com.merlab.stackflow.scenario.Revision;
import com.merlab.stackflow.scenario.ScenarioContent;
import com.merlab.stackflow.scenario.ScenarioManager;
import com.merlab.stackflow.scenario.ScenarioRunService;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Users;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The reference run of a scenario (GSM7.2) on stackflowdb_test; every test is rolled back. */
@QuarkusTest
class ScenarioReferenceTest {

    private static final String OWNER = "reference-owner";
    private static final String MEMBER = "reference-member";
    private static final String STRANGER = "reference-stranger";

    @Inject
    ScenarioRunService runs;

    @Inject
    ScenarioManager scenarios;

    @Inject
    PipelineService pipelines;

    @Inject
    ProjectService projects;

    @Inject
    UserDao users;

    @Inject
    EntityManager em;

    private long project;

    /** A scenario of the member in a project of the owner. */
    private long scenario() {
        for (String name : List.of(OWNER, MEMBER, STRANGER)) {
            users.save(new Users(null, name, name + "@merlab.local", "x".repeat(60)));
        }
        project = projects.create(OWNER, "Voice", null).getId();
        projects.addMember(OWNER, false, project, users.findByUsername(MEMBER).getId());
        pipelines.save(OWNER, false, project, new PipelineDefinition(List.of(PipelineStep.of(StepKind.RPN, "norm"))));
        return scenarios.create(MEMBER, false, new ScenarioContent("Voice", null, project, null, List.of(), Map.of(),
                List.of(StackElement.signal(List.of(1.0, 2.0))))).id();
    }

    private long run(long scenario, double value) {
        long id = runs.start(OWNER, false, scenario, Revision.FIXED, "job-1").runId();
        assertTrue(runs.complete(id, new PipelineRun(project, 1, pipelines.find(project, 1).pipeline().program(), Map.of(),
                List.of(), new PipelineOutcome(List.of(StackElement.scalar(value)), Map.of(), List.of()))));
        em.flush();
        em.clear();
        return id;
    }

    @Test
    @TestTransaction
    void aRunBecomesTheReference() {
        long id = scenario();
        long first = run(id, 2);
        long second = run(id, 2.5);
        assertThrows(ConflictException.class, () -> runs.withReference(OWNER, false));
        assertThrows(ConflictException.class, () -> runs.compareToReference(id, second, 0));
        assertEquals(first, scenarios.setReference(MEMBER, false, id, first).goldenRunId());
        em.flush();
        em.clear();
        assertEquals(first, scenarios.get(OWNER, false, id).goldenRunId());
        Comparison comparison = runs.compareToReference(id, second, 0.1);
        assertEquals(first + " " + second + " outputs[0].value", comparison.runA() + " " + comparison.runB() + " "
                + comparison.differences().get(0).path());
        assertTrue(runs.compare(OWNER, false, id, second, first, 0.5).equal());
        assertEquals(List.of(id), runs.withReference(OWNER, false));
        assertEquals(List.of(id), runs.withReference(MEMBER, false));
        assertTrue(runs.withReference(null, true).contains(id));
        assertThrows(ConflictException.class, () -> runs.withReference(STRANGER, false));
    }

    @Test
    @TestTransaction
    void whatCannotBeAReference() {
        long id = scenario();
        long other = scenarios.create(MEMBER, false,
                new ScenarioContent("Draft", null, null, null, List.of(), Map.of(), List.of())).id();
        long done = run(id, 2);
        long running = runs.start(OWNER, false, id, Revision.FIXED, "job-2").runId();
        assertThrows(ConflictException.class, () -> scenarios.setReference(MEMBER, false, id, running));
        assertThrows(ValidationFailedException.class, () -> scenarios.setReference(MEMBER, false, other, done));
        assertThrows(ValidationFailedException.class, () -> scenarios.setReference(MEMBER, false, id, 999_999_999));
        assertThrows(ForbiddenException.class, () -> scenarios.setReference(OWNER, false, id, done));
        assertThrows(NotFoundException.class, () -> scenarios.setReference(STRANGER, false, id, done));
        assertThrows(NotFoundException.class, () -> runs.compare(STRANGER, false, id, done, done, 0));
        assertThrows(NotFoundException.class, () -> runs.compare(MEMBER, false, other, done, done, 0));
        assertThrows(ConflictException.class, () -> runs.compare(MEMBER, false, id, done, running, 0));
        assertFalse(scenarios.get(MEMBER, false, id).goldenRunId() != null);
    }
}
