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
package com.merlab.stackflow.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.application.ml.MLCoreService;
import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.pipeline.PipelineStep;
import com.merlab.stackflow.domain.pipeline.StepKind;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.storage.dao.PipelineDao;
import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.entity.PipelineVersions;
import com.merlab.stackflow.storage.entity.Pipelines;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.event.Event;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link PipelineServiceBean} (GSM2.3): versions, and who may change them. The DAO remembers what it stores. */
class PipelineServiceBeanTest {

    private static final long PROJECT = 4;
    private static final PipelineDefinition FFT = program(PipelineStep.of(StepKind.RPN, "fft"));

    private final Users grace = new Users(6L, "grace", "grace@merlab.local", "hash");
    private final Users ada = new Users(7L, "ada", "ada@merlab.local", "hash");
    private final Users root = new Users(1L, "root", "root@merlab.local", "hash");
    private final TreeMap<Integer, PipelineVersions> stored = new TreeMap<>();
    private Pipelines pipeline;
    private DataManagerService data;
    private Event<EntityChangedEvent> changes;
    private PipelineServiceBean service;

    private static PipelineDefinition program(PipelineStep... steps) {
        return new PipelineDefinition(List.of(steps));
    }

    @BeforeEach
    void setUp() {
        Projects project = new Projects("Voice", null, grace);
        project.setId(PROJECT);
        ProjectService projects = mock(ProjectService.class);
        when(projects.get(any(), anyBoolean(), anyLong())).thenReturn(project);
        when(projects.get("linus", false, PROJECT)).thenThrow(new NotFoundException("Project not found: 4"));
        UserDao users = mock(UserDao.class);
        for (Users user : List.of(grace, ada, root)) {
            when(users.findByUsername(user.getUsername())).thenReturn(user);
        }
        PipelineDao dao = mock(PipelineDao.class);
        when(dao.findByProject(PROJECT)).thenAnswer(call -> pipeline);
        doAnswer(call -> {
            pipeline = call.getArgument(0);
            pipeline.setId(9L);
            return null;
        }).when(dao).save(any(Pipelines.class));
        doAnswer(call -> {
            PipelineVersions version = call.getArgument(0);
            stored.put(version.getVersionNumber(), version);
            return null;
        }).when(dao).save(any(PipelineVersions.class));
        when(dao.lastVersion(9)).thenAnswer(call -> stored.isEmpty() ? 0 : stored.lastKey());
        when(dao.findVersion(anyLong(), anyInt()))
                .thenAnswer(call -> stored.get(call.<Integer>getArgument(1)));
        when(dao.findVersions(9, 0, 50)).thenAnswer(call -> List.copyOf(stored.descendingMap().values()));
        MerLabCorePort merLabCore = mock(MerLabCorePort.class);
        when(merLabCore.listRpnOperations()).thenReturn(List.of(new OperationDescriptor("fft", "fft", "FFT", 1, null,
                null, OperationSource.MERLABCORE_RPN, false)));
        data = mock(DataManagerService.class);
        changes = mock();
        service = new PipelineServiceBean(projects, mock(ProjectDao.class), dao, users, data, merLabCore,
                mock(MLCoreService.class), new MerlynixSteps(null, merLabCore, null, null), changes);
    }

    @Test
    void aProjectStartsEmpty() {
        SavedPipeline empty = service.get("ada", false, PROJECT);
        assertNull(empty.version());
        assertEquals(List.of(), empty.program().steps());
        assertEquals(List.of(), service.versions("ada", false, PROJECT, 0, 50));
        assertEquals(0, service.countVersions("ada", false, PROJECT));
    }

    @Test
    void everySaveIsANewVersionInUse() {
        PipelineDefinition options = program(new PipelineStep(StepKind.RPN, "fft", Map.of("alignment", "END")));
        assertEquals(1, service.save("grace", false, PROJECT, FFT).version());
        SavedPipeline second = service.save("root", true, PROJECT, options);
        assertEquals(2, second.version());
        assertTrue(second.current());
        assertEquals(options, second.program());
        assertEquals(1L, second.createdBy());
        assertEquals(second, service.get("ada", false, PROJECT));
        assertEquals(3, service.save("grace", false, PROJECT, program()).version(), "it may be emptied");
        verify(changes).fire(new EntityChangedEvent("root", EntityChangedEvent.PROJECT, PROJECT,
                EntityChangedEvent.UPDATE, "pipeline version 2 saved"));
    }

    @Test
    void goingBackLosesNothing() {
        service.save("grace", false, PROJECT, FFT);
        service.save("grace", false, PROJECT, program());
        SavedPipeline first = service.use("grace", false, PROJECT, 1);
        assertTrue(first.current());
        assertEquals(FFT, service.get("grace", false, PROJECT).program());
        assertEquals(List.of(false, true), service.versions("ada", false, PROJECT, 0, 50).stream()
                .map(SavedPipeline::current).toList());
        assertEquals(3, service.save("grace", false, PROJECT, FFT).version(), "the next number, not 2 again");
        ValidationFailedException e = assertThrows(ValidationFailedException.class,
                () -> service.use("grace", false, PROJECT, 9));
        assertEquals("version", e.details().get(0).field());
    }

    @Test
    void aMemberSeesItButDoesNotChangeIt() {
        service.save("grace", false, PROJECT, FFT);
        assertEquals(1, service.get("ada", false, PROJECT).version());
        assertThrows(ForbiddenException.class, () -> service.save("ada", false, PROJECT, FFT));
        assertThrows(ForbiddenException.class, () -> service.use("ada", false, PROJECT, 1));
        assertThrows(NotFoundException.class, () -> service.get("linus", false, PROJECT));
        assertThrows(NotFoundException.class, () -> service.save("linus", false, PROJECT, FFT));
        assertEquals(1, stored.size());
    }

    @Test
    void onlyDataOfTheOwnerOfTheProjectIsLoaded() {
        when(data.owner("signal:1")).thenReturn("grace");
        when(data.owner("signal:2")).thenReturn("root");
        when(data.owner("signal:3")).thenReturn(null);
        when(data.owner("signal:4")).thenThrow(new NotFoundException("no"));
        service.save("root", true, PROJECT, program(PipelineStep.of(StepKind.LOAD, "signal:1")));
        ValidationFailedException e = assertThrows(ValidationFailedException.class, () -> service.save("root", true,
                PROJECT, program(PipelineStep.of(StepKind.LOAD, "signal:1"), PipelineStep.of(StepKind.LOAD, "signal:2"),
                        PipelineStep.of(StepKind.LOAD, "signal:3"), PipelineStep.of(StepKind.LOAD, "signal:4"))));
        assertEquals(List.of("steps[1].operation", "steps[2].operation", "steps[3].operation"),
                e.details().stream().map(ErrorDetail::field).toList());
    }

    @Test
    void onlyTheVersionInUseLends() {
        when(data.owner(any())).thenReturn("grace");
        assertNull(service.toRun("ada", false, PROJECT, null).pipeline().version());
        service.save("grace", false, PROJECT, program(PipelineStep.of(StepKind.LOAD, "signal:1")));
        service.save("grace", false, PROJECT, program(PipelineStep.of(StepKind.LOAD, "signal:2")));
        ProgramToRun old = service.toRun("ada", false, PROJECT, 1);
        assertEquals(1, old.pipeline().version());
        assertEquals("grace", old.owner());
        assertEquals(Set.of("signal:2"), old.lent());
        assertEquals(2, service.toRun("ada", false, PROJECT, null).pipeline().version());
        assertThrows(ValidationFailedException.class, () -> service.toRun("ada", false, PROJECT, 3));
        assertThrows(NotFoundException.class, () -> service.toRun("linus", false, PROJECT, null));
    }

    @Test
    void aWrongProgramIsNotSaved() {
        assertThrows(ValidationFailedException.class,
                () -> service.save("grace", false, PROJECT, program(PipelineStep.of(StepKind.RPN, "low-pass"))));
        assertTrue(stored.isEmpty());
        verify(changes, never()).fire(any());
    }
}
