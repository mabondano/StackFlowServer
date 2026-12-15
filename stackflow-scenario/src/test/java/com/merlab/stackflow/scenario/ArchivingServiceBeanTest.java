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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.scenario.SavedArchive.Type;
import com.merlab.stackflow.storage.dao.ArchiveDao;
import com.merlab.stackflow.storage.dao.ArchiveDao.Owner;
import com.merlab.stackflow.storage.entity.Archives;
import com.merlab.stackflow.storage.entity.Users;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** {@link ArchiveContent}, {@link ArchiveKeeper} and {@link ArchivingServiceBean} (G5.2). */
class ArchivingServiceBeanTest {

    private static final ScenarioContent SCENARIO = new ScenarioContent("calm", null, 4L, 3,
            List.of(new ScenarioContent.Data("signal:12", "input"), new ScenarioContent.Data("file:7", null)),
            Map.of("window", 3), List.of(StackElement.signal(List.of(1.0, 2.5)).withMeta("unit", "V")));
    private static final UseCaseContent USE_CASE = new UseCaseContent("idea", "why",
            List.of(new UseCaseContent.Reference("PROJECT", 4, null)),
            List.of(new UseCaseContent.Operation("note", null)), Map.of("k", 2),
            List.of(new UseCaseStep("a", UseCaseStep.Kind.RPN, null, null, null, "1 2 +", null)), "a");

    private final ArchiveDao dao = mock(ArchiveDao.class);
    private final ScenarioManager scenarios = mock(ScenarioManager.class);
    private final UseCaseService useCases = mock(UseCaseService.class);
    private final ConfigProvider config = mock(ConfigProvider.class);
    private final ArchiveKeeper keeper = new ArchiveKeeper(dao, config);
    private final ArchivingService service = new ArchivingServiceBean(dao, scenarios, useCases);

    private void keep(String after, String why) {
        keeper.keep(Owner.scenario(6), "{\"é\":1}", after, why, new Users(5L, "ada", "ada@merlab.local", "hash"));
    }

    private static Archives archive(long id, Owner owner, int version, String content) {
        Archives archive = mock(Archives.class);
        when(archive.getId()).thenReturn(id);
        when(archive.getScenarioId()).thenReturn(owner.scenarioId());
        when(archive.getUseCaseId()).thenReturn(owner.useCaseId());
        when(archive.getVersion()).thenReturn(version);
        when(archive.getContent()).thenReturn(content);
        when(archive.getCreatedAt()).thenReturn(Instant.EPOCH);
        return archive;
    }

    @Test
    void theContentComesBackTheSame() {
        assertEquals(SCENARIO, ArchiveContent.scenario(ArchiveContent.write(SCENARIO)));
        assertEquals(USE_CASE, ArchiveContent.useCase(ArchiveContent.write(USE_CASE)));
        ScenarioContent empty = new ScenarioContent("x", null, null, null, List.of(), Map.of(), List.of());
        assertEquals(empty, ArchiveContent.scenario(ArchiveContent.write(empty)));
    }

    @Test
    void onlyTheLastVersionsStay() {
        keep("{\"é\":1}", "before a change");
        verify(dao, never()).save(any());

        when(dao.lastVersion(Owner.scenario(6))).thenReturn(49, 50, 7, 7);
        keep("{}", "x".repeat(501));
        ArgumentCaptor<Archives> saved = ArgumentCaptor.forClass(Archives.class);
        verify(dao).save(saved.capture());
        assertEquals("50 500 8 5 {\"é\":1}", saved.getValue().getVersion() + " "
                + saved.getValue().getDescription().length() + " " + saved.getValue().getSizeBytes() + " "
                + saved.getValue().getUserId() + " " + saved.getValue().getContent());
        verify(dao, never()).prune(any(), anyInt());
        keep("{}", "y");
        verify(dao).prune(Owner.scenario(6), 1);

        when(config.find(ConfigKeys.ARCHIVE_MAX_VERSIONS)).thenReturn(Optional.of("3"), Optional.of("none"));
        keep("{}", "y");
        verify(dao).prune(Owner.scenario(6), 5);
        keep("{}", "y"); // a wrong value: the standard counts
        verify(dao, never()).prune(Owner.scenario(6), 8);
    }

    @Test
    void goingBackKeepsTheStateBefore() {
        Archives old = archive(40, Owner.scenario(6), 3, ArchiveContent.write(SCENARIO));
        Archives backup = archive(41, Owner.scenario(6), 5, null);
        when(dao.findById(40)).thenReturn(old);
        when(dao.lastVersion(Owner.scenario(6))).thenReturn(4);
        when(dao.find(Owner.scenario(6), 0, 1)).thenReturn(List.of(backup));
        when(scenarios.isVisible("ada", false, 6)).thenReturn(true);
        ArchivingService.Restored restored = service.rollback("ada", false, 40, " bad window ");
        assertEquals(41L, restored.backup());
        assertEquals(3, restored.archive().version());
        verify(scenarios).update("ada", false, 6, SCENARIO, "before the rollback to version 3: bad window");

        when(dao.lastVersion(Owner.scenario(6))).thenReturn(5);
        assertNull(service.rollback("ada", false, 40, null).backup(), "nothing has changed");

        Archives idea = archive(50, Owner.useCase(2), 1, ArchiveContent.write(USE_CASE));
        when(dao.findById(50)).thenReturn(idea);
        when(useCases.isVisible("ada", false, 2)).thenReturn(true);
        service.rollback("ada", false, 50, null);
        verify(useCases).update(eq("ada"), eq(false), eq(2L), eq(USE_CASE), eq("before the rollback to version 1"));
    }

    @Test
    void whoDoesNotSeeItFindsNothing() {
        Archives old = archive(40, Owner.scenario(6), 3, "{}");
        when(dao.findById(40)).thenReturn(old);
        assertThrows(NotFoundException.class, () -> service.get("eve", false, 40));
        assertThrows(NotFoundException.class, () -> service.get("eve", false, 99));
        assertThrows(NotFoundException.class, () -> service.rollback("eve", false, 40, null));
        assertEquals("Scenario not found: 6", assertThrows(NotFoundException.class,
                () -> service.list("eve", false, Type.SCENARIO, 6, 0, 5)).getMessage());
        assertEquals("Use case not found: 6", assertThrows(NotFoundException.class,
                () -> service.count("eve", false, Type.USE_CASE, 6)).getMessage());
        verify(scenarios, never()).update(any(), eq(false), eq(6L), any(), any());
    }
}
