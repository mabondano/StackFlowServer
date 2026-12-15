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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.pipeline.LentData;
import com.merlab.stackflow.pipeline.PipelineExecutor;
import com.merlab.stackflow.pipeline.PipelineService;
import com.merlab.stackflow.pipeline.ProgramToRun;
import com.merlab.stackflow.pipeline.SavedPipeline;
import com.merlab.stackflow.storage.dao.ScenarioDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.ScenarioEntities;
import com.merlab.stackflow.storage.entity.Scenarios;
import com.merlab.stackflow.storage.entity.Users;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link ScenarioManagerBean} (GSM5.2): grace owns project 4, ada is a member, linus a stranger and root an ADMIN. */
class ScenarioManagerBeanTest {

    private final ScenarioDao dao = mock(ScenarioDao.class);
    private final ProjectService projects = mock(ProjectService.class);
    private final PipelineService pipelines = mock(PipelineService.class);
    private final PipelineExecutor executor = mock(PipelineExecutor.class);
    private final LentData lent = mock(LentData.class);
    private final Map<String, Users> users = new HashMap<>();
    private final ProgramToRun program = new ProgramToRun(
            new SavedPipeline(4, 3, true, new PipelineDefinition(List.of()), 1L, null), "grace", Set.of());
    private ScenarioManagerBean service;
    private Projects project;
    private long nextId = 20;

    @BeforeEach
    void setUp() {
        UserDao userDao = mock(UserDao.class);
        long id = 1;
        for (String name : List.of("grace", "ada", "linus", "root")) {
            Users user = new Users(id++, name, name + "@merlab.local", "hash");
            Roles role = mock(Roles.class);
            when(role.getName()).thenReturn("root".equals(name) ? "ADMIN" : "ANALYST");
            user.setRolesList(List.of(role));
            users.put(name, user);
            when(userDao.findByUsername(name)).thenReturn(user);
        }
        project = new Projects("Voice", null, users.get("grace"));
        project.setId(4L);
        for (String name : List.of("grace", "ada")) {
            when(projects.get(name, false, 4)).thenReturn(project);
            when(projects.isVisible(name, false, 4)).thenReturn(true);
        }
        when(projects.get("linus", false, 4)).thenThrow(new NotFoundException("Project not found: 4"));
        when(pipelines.find(eq(4L), any())).thenReturn(program);
        when(pipelines.find(4, 9)).thenReturn(null);
        when(lent.mayUse(any(), any(), anyBoolean(), any())).thenReturn(true);
        doAnswer(call -> {
            withIds(call.getArgument(0));
            return null;
        }).when(dao).save(any(Scenarios.class));
        doAnswer(call -> {
            withIds(call.getArgument(0));
            return null;
        }).when(dao).update(any(Scenarios.class));
        service = new ScenarioManagerBean(dao, userDao, projects, pipelines, executor, lent, mock(ArchiveKeeper.class));
    }

    /** What the database does. */
    private void withIds(Scenarios scenario) throws ReflectiveOperationException {
        set(scenario, 5L);
        when(dao.findById(5)).thenReturn(scenario);
        for (ScenarioEntities entity : scenario.getEntities()) {
            if (entity.getId() == null) {
                set(entity, nextId++);
            }
        }
    }

    private static void set(Object entity, long id) throws ReflectiveOperationException {
        Field field = entity.getClass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }

    private static ScenarioContent content(Long projectId, Integer version, String... refs) {
        return new ScenarioContent("Noisy voice", "44.1 kHz", projectId, version,
                List.of(refs).stream().map(ref -> new ScenarioContent.Data(ref, "input")).toList(), Map.of("cutoff", 0.2),
                List.of(StackElement.scalar(7).withMeta("unit", "V")));
    }

    private static void assertField(String field, Runnable call) {
        ValidationFailedException e = assertThrows(ValidationFailedException.class, call::run);
        assertEquals(field, e.details().get(0).field());
    }

    @Test
    void itIsStoredAsItWasWritten() {
        when(executor.missing(eq("ada"), eq(false), eq(program), any())).thenReturn(List.of());
        SavedScenario saved = service.create("ada", false, content(4L, null, "signal:12", "dataset:3"));
        assertEquals("Noisy voice 44.1 kHz 4 3 2", saved.name() + " " + saved.description() + " " + saved.projectId()
                + " " + saved.pipelineVersion() + " " + saved.createdBy());
        assertEquals(List.of(new SavedScenario.Data(20, "signal:12", "input", true),
                new SavedScenario.Data(21, "dataset:3", "input", true)), saved.data());
        assertEquals(Map.of("cutoff", 0.2), saved.config());
        assertEquals(1, saved.stackSnapshot().size());
        assertEquals(Map.of("unit", "V"), saved.stackSnapshot().get(0).meta());
        assertTrue(saved.ready());
        assertNull(saved.goldenRunId());
        verify(pipelines).find(4, null);
    }

    @Test
    void aDraftGetsItsProjectLater() {
        when(lent.mayUse("signal:12", "ada", false, null)).thenReturn(true, false);
        SavedScenario draft = service.create("ada", false, content(null, null, "signal:12"));
        assertFalse(draft.ready());
        assertEquals(List.of("projectId", "signal:12"), draft.missing());
        when(executor.missing(any(), anyBoolean(), any(), any()))
                .thenReturn(List.of(new ErrorDetail("config.window", "the program uses this name")));
        SavedScenario changed = service.update("ada", false, 5, content(4L, 3, "signal:12"));
        assertEquals(List.of("config.window"), changed.missing());
        assertEquals(4, changed.projectId());
        assertNull(service.update("ada", false, 5, content(null, null)).pipelineVersion());
        verify(dao, times(2)).lock(5);
    }

    @Test
    void whatIsWrongIsNamed() {
        assertField("pipelineVersion", () -> service.create("ada", false, content(null, 3)));
        assertField("pipelineVersion", () -> service.create("ada", false, content(4L, 9)));
        when(lent.mayUse("signal:13", "ada", false, program)).thenReturn(false);
        assertField("data[1].ref", () -> service.create("ada", false, content(4L, 3, "signal:12", "signal:13")));
        assertThrows(NotFoundException.class, () -> service.create("linus", false, content(4L, 3)));
        assertThrows(UnauthorizedException.class, () -> service.create("deleted", false, content(null, null)));
        verify(dao, never()).save(any(Scenarios.class));
    }

    @Test
    void whoMayDoWhat() {
        service.create("ada", false, content(4L, 3, "signal:12"));
        ScenarioContent change = content(4L, 3);
        assertThrows(NotFoundException.class, () -> service.get("linus", false, 5));
        assertFalse(service.isVisible("linus", false, 5));
        assertFalse(service.isVisible("ada", false, 6));
        assertTrue(service.isVisible("grace", false, 5));
        assertThrows(NotFoundException.class, () -> service.update("linus", false, 5, change));
        assertThrows(NotFoundException.class, () -> service.delete("linus", false, 5));
        assertThrows(ForbiddenException.class, () -> service.update("grace", false, 5, change));
        assertThrows(ForbiddenException.class, () -> service.removeData("grace", false, 5, 20));
        service.update("root", true, 5, change);
        service.delete("grace", false, 5);
        verify(dao).delete(any());
    }

    /** P2: only then the owner of the project may change it. */
    @Test
    void aScenarioWithoutItsCreator() throws ReflectiveOperationException {
        Scenarios scenario = new Scenarios(null, "Noisy voice");
        scenario.setProject(project);
        withIds(scenario);
        assertNull(service.update("grace", false, 5, content(4L, 3, "signal:12")).createdBy());
        verify(lent, atLeastOnce()).mayUse("signal:12", null, false, program);
        assertThrows(ForbiddenException.class, () -> service.update("ada", false, 5, content(4L, 3)));
        assertThrows(ForbiddenException.class, () -> service.delete("ada", false, 5));
    }

    /** The member left the project: the scenario still belongs to the member. */
    @Test
    void whoLeftTheProjectKeepsTheScenario() {
        service.create("ada", false, content(4L, 3));
        when(projects.isVisible("ada", false, 4)).thenReturn(false);
        when(projects.get("ada", false, 4)).thenThrow(new NotFoundException("Project not found: 4"));
        assertEquals(4, service.update("ada", false, 5, content(4L, 3)).projectId());
        service.update("ada", false, 5, content(null, null));
        assertThrows(NotFoundException.class, () -> service.update("ada", false, 5, content(4L, 3)));
    }

    @Test
    void theDataListChangesOneByOne() {
        service.create("ada", false, content(4L, 3, "signal:12"));
        assertEquals(new SavedScenario.Data(21, "file:7", null, true),
                service.addData("ada", false, 5, new ScenarioContent.Data("file:7", null)));
        service.removeData("ada", false, 5, 20);
        assertEquals(List.of("file:7"), service.get("ada", false, 5).data().stream().map(SavedScenario.Data::ref)
                .toList());
        assertThrows(NotFoundException.class, () -> service.removeData("ada", false, 5, 20));
        when(lent.mayUse("file:7", "ada", false, program)).thenReturn(false);
        assertField("ref", () -> service.addData("ada", false, 5, new ScenarioContent.Data("file:7", null)));
        assertFalse(service.get("ada", false, 5).data().get(0).available());
        service.update("ada", false, 5, content(4L, 3, "file:7")); // it was there before
        when(lent.mayUse(any(), any(), anyBoolean(), any())).thenReturn(true);
        for (int i = 1; i < ScenarioManager.MAX_DATA; i++) {
            service.addData("ada", false, 5, new ScenarioContent.Data("signal:12", null));
        }
        assertField("data", () -> service.addData("ada", false, 5, new ScenarioContent.Data("signal:12", null)));
    }
}
