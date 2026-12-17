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
package com.merlab.stackflow.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineService;
import com.merlab.stackflow.pipeline.ProgramToRun;
import com.merlab.stackflow.pipeline.SavedPipeline;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.scenario.UseCaseContent.Operation;
import com.merlab.stackflow.scenario.UseCaseContent.Reference;
import com.merlab.stackflow.scenario.UseCaseStep.Kind;
import com.merlab.stackflow.storage.dao.UseCaseDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.UseCases;
import com.merlab.stackflow.storage.entity.Users;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

/** {@link UseCaseServiceBean} (GSM8.2, steps GSM10.2): ada sees project 4 and scenario 6; use case 2 is hers. */
class UseCaseServiceBeanTest {

    private static final Reference PROJECT = new Reference("PROJECT", 4, "indicators");
    private static final Reference SCENARIO = new Reference("SCENARIO", 6, null);
    private static final List<Operation> OPERATIONS = List.of(new Operation("Compare results", Map.of("tolerance", 0.001)),
            new Operation("Tell me", null));

    private final UseCaseDao dao = mock(UseCaseDao.class);
    private final ProjectService projects = mock(ProjectService.class);
    private final ScenarioManager scenarios = mock(ScenarioManager.class);
    private final ScenarioRunService scenarioRuns = mock(ScenarioRunService.class);
    private final PipelineService pipelines = mock(PipelineService.class);
    private final PipelineExecutor executor = mock(PipelineExecutor.class);
    private UseCases stored;
    private UseCaseServiceBean service;

    @BeforeEach
    void setUp() {
        UserDao users = mock(UserDao.class);
        Users ada = new Users(1L, "ada", "ada@merlab.local", "hash");
        when(users.findByUsername("ada")).thenReturn(ada);
        when(users.findByUsername("bob")).thenReturn(new Users(2L, "bob", "bob@merlab.local", "hash"));
        when(projects.isVisible("ada", false, 4)).thenReturn(true);
        when(scenarios.isVisible("ada", false, 6)).thenReturn(true);
        stored = useCase(ada);
        stored.change("EURUSD", null, null);
        stored.addReference("PROJECT", 4, null);
        stored.addReference("SCENARIO", 99, "deleted");
        when(dao.findById(2)).thenReturn(stored);
        MerLabCorePort merLabCore = mock(MerLabCorePort.class);
        OperationDescriptor minus = mock(OperationDescriptor.class);
        when(minus.token()).thenReturn("-");
        when(minus.arity()).thenReturn(2);
        when(merLabCore.listRpnOperations()).thenReturn(List.of(minus));
        when(pipelines.find(4, null)).thenReturn(program(3));
        when(pipelines.find(4, 3)).thenReturn(program(3));
        scenarioNeeds();
        service = new UseCaseServiceBean(dao, users, projects, scenarios, scenarioRuns, pipelines, executor,
                merLabCore, mock(MLCoreService.class), null, mock(ArchiveKeeper.class));
    }

    private static UseCases useCase(Users user) {
        UseCases useCase = spy(new UseCases(user));
        when(useCase.getId()).thenReturn(2L);
        return useCase;
    }

    private static ProgramToRun program(int version) {
        return new ProgramToRun(new SavedPipeline(4, version, true, new PipelineDefinition(List.of()), 1L, null), "ada",
                Set.of());
    }

    private void scenarioNeeds(String... missing) {
        when(scenarioRuns.check("ada", false, 6, Revision.FIXED)).thenReturn(new ScenarioReadiness(6,
                missing.length == 0 ? ScenarioReadiness.State.READY : ScenarioReadiness.State.NOT_READY,
                List.of(missing).stream().map(field -> new ErrorDetail(field, "x")).toList(), null, null));
    }

    private static UseCaseContent content(Reference... references) {
        return new UseCaseContent("Markets", "Two markets", List.of(references), OPERATIONS, Map.of(), List.of(), null);
    }

    private static UseCaseContent steps(UseCaseStep... steps) {
        return new UseCaseContent("Markets", null, List.of(), List.of(), Map.of("k", 3), List.of(steps), steps[0].name());
    }

    private static UseCaseStep step(String name, Kind kind, Long id, Integer version, String operation, String... input) {
        return new UseCaseStep(name, kind, id, version, List.of(input), operation, null);
    }

    @Test
    void itReadsWhatIsStored() {
        when(dao.findByUser(1)).thenReturn(List.of(stored));
        SavedUseCase one = service.list("ada", false).get(0);
        assertEquals(List.of(true, false), one.available(), "the deleted scenario is still named");
        assertEquals(List.of(), one.content().operations());
        assertEquals(1, one.createdBy());
        assertEquals(one, service.get("ada", false, 2));
    }

    @Test
    void itIsStoredWithItsOperations() {
        ArgumentCaptor<UseCases> saved = ArgumentCaptor.forClass(UseCases.class);
        assertThrows(NullPointerException.class, () -> service.create("ada", false, content(SCENARIO, PROJECT)),
                "only the database gives it an id");
        verify(dao).save(saved.capture());
        assertEquals("[{\"name\":\"Compare results\",\"params\":{\"tolerance\":0.001}},{\"name\":\"Tell me\"}]",
                saved.getValue().getOperationsJson());
        assertEquals(List.of("SCENARIO", "PROJECT"), saved.getValue().getReferences().stream()
                .map(one -> one.getObjectType()).toList());
    }

    @Test
    void aChangeReplacesEverything() {
        Reference gone = new Reference("SCENARIO", 99, "still there");
        SavedUseCase changed = service.update("ada", false, 2, content(gone, SCENARIO));
        assertEquals(content(gone, SCENARIO), changed.content());
        assertEquals(List.of(false, true), changed.available());
        assertNotNull(changed.updatedAt());
        InOrder order = inOrder(dao);
        order.verify(dao).lock(2);
        order.verify(dao).findById(2);
        order.verify(dao).update(stored);
        assertNull(service.update("ada", false, 2, new UseCaseContent("Empty", null, List.of(), List.of(),
                Map.of(), List.of(), null)).content().description());
        assertNull(stored.getOperationsJson());
    }

    @Test
    void theStepsAreStoredWithTheirVersion() {
        UseCaseStep calm = step("calm", Kind.SCENARIO, 6L, null, null);
        UseCaseStep minus = step("minus", Kind.RPN, null, null, "-", "calm", "calm");
        SavedUseCase saved = service.update("ada", false, 2,
                steps(calm, step("filtered", Kind.PROJECT, 4L, null, null, "calm"), minus));
        assertEquals(steps(calm, step("filtered", Kind.PROJECT, 4L, 3, null, "calm"), minus), saved.content());
        assertEquals("{\"k\":3}|calm", stored.getConfigJson() + "|" + stored.getOutputStep());
        assertEquals("[{\"name\":\"calm\",\"kind\":\"SCENARIO\",\"id\":6},{\"name\":\"filtered\",\"kind\":\"PROJECT\","
                + "\"id\":4,\"pipelineVersion\":3,\"input\":[\"calm\"]},{\"name\":\"minus\",\"kind\":\"RPN\","
                + "\"input\":[\"calm\",\"calm\"],\"operation\":\"-\"}]", stored.getStepsJson());
        assertTrue(saved.ready());
    }

    @Test
    void itSaysWhatIsMissing() {
        assertEquals(List.of("steps"), service.get("ada", false, 2).missing());
        when(executor.missing(eq("ada"), eq(false), any(), any())).thenReturn(List.of(new ErrorDetail("data", "more"),
                new ErrorDetail("config.window", "needed"), new ErrorDetail("signal:12", "gone")));
        scenarioNeeds("projectId");
        UseCaseStep[] steps = {step("calm", Kind.SCENARIO, 6L, null, null), step("a", Kind.PROJECT, 4L, 3, null, "calm"),
            step("b", Kind.PROJECT, 4L, 3, null), step("c", Kind.RPN, null, null, "-")};
        assertEquals(List.of("steps[0].scenario.projectId", "config.window", "steps[1].project.signal:12", "steps[2].input",
                "steps[2].project.signal:12", "steps[3].input", "steps[3].signal:12"),
                service.update("ada", false, 2, steps(steps)).missing());
        when(scenarioRuns.check("ada", false, 6, Revision.FIXED))
                .thenReturn(ScenarioReadiness.refused(6, ScenarioReadiness.State.FORBIDDEN));
        assertEquals(List.of("steps[0].id"), service.update("ada", false, 2, steps(steps[0])).missing(), "no member now");
        when(scenarios.isVisible("ada", false, 6)).thenReturn(false);
        assertEquals(List.of("steps[0].id"), service.update("ada", false, 2, steps(steps[0])).missing(),
                "what was there may stay");
    }

    @Test
    void aStepOnlyRunsWhatTheUserSees() {
        for (UseCaseStep wrong : List.of(step("x", Kind.SCENARIO, 4L, null, null),
                step("x", Kind.PROJECT, 5L, null, null))) {
            assertEquals("steps[0].id", assertThrows(ValidationFailedException.class,
                    () -> service.create("ada", false, steps(wrong))).details().get(0).field());
        }
        assertEquals("steps[0].pipelineVersion", assertThrows(ValidationFailedException.class, () -> service.create("ada",
                false, steps(step("x", Kind.PROJECT, 4L, 9, null)))).details().get(0).field());
        verify(dao, never()).save(any(UseCases.class));
    }

    @Test
    void onlyWhatTheUserSees() {
        for (Reference wrong : List.of(new Reference("PROJECT", 5, null), new Reference("SCENARIO", 4, null),
                new Reference("USE_CASE", 2, null))) {
            ValidationFailedException e = assertThrows(ValidationFailedException.class,
                    () -> service.create("ada", false, content(PROJECT, wrong)));
            assertEquals("references[1].id", e.details().get(0).field());
        }
        verify(dao, never()).save(any(UseCases.class));
    }

    @Test
    void itIsPersonal() {
        assertThrows(NotFoundException.class, () -> service.get("bob", false, 2));
        assertThrows(NotFoundException.class, () -> service.update("bob", false, 2, content()));
        assertThrows(NotFoundException.class, () -> service.delete("bob", false, 2));
        assertThrows(NotFoundException.class, () -> service.get("ada", false, 3));
        assertThrows(UnauthorizedException.class, () -> service.list("gone", false));
        verify(dao, never()).delete(any());
        OpenableUseCase openable = new OpenableUseCase(service);
        assertEquals("USE_CASE", openable.type());
        assertTrue(openable.isAvailable("ada", false, 2));
        assertTrue(openable.isAvailable("bob", true, 2));
        assertFalse(openable.isAvailable("bob", false, 2));
        assertFalse(openable.isAvailable("bob", true, 3));
        service.delete("bob", true, 2);
        verify(dao).delete(stored);
    }
}
