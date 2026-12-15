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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.dao.WorkspaceDao;
import com.merlab.stackflow.storage.entity.Users;
import com.merlab.stackflow.storage.entity.Workspaces;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link WorkspaceServiceBean} (GSM4.2): workspace 7 of grace opens project 4; linus sees neither. */
class WorkspaceServiceBeanTest {

    private static final Map<String, Object> SCREEN = Map.of("layout", "Full editor", "selectedNode", 2);

    private final WorkspaceDao dao = mock(WorkspaceDao.class);
    private final ProjectService projects = mock(ProjectService.class);
    private WorkspaceServiceBean service;
    private Workspaces stored;

    @BeforeEach
    void setUp() {
        UserDao users = mock(UserDao.class);
        long id = 1;
        for (String name : List.of("root", "grace", "linus")) {
            when(users.findByUsername(name)).thenReturn(new Users(id++, name, name + "@merlab.local", "hash"));
        }
        when(projects.isVisible("grace", false, 4)).thenReturn(true);
        when(projects.isVisible("root", true, 4)).thenReturn(true);
        stored = new Workspaces(users.findByUsername("grace"), "Audio", "PROJECT", 4, "{\"layout\":\"Full editor\"}") {
            @Override
            public Long getId() {
                return 7L;
            }
        };
        when(dao.findById(7)).thenReturn(stored);
        when(dao.findByUser(2)).thenReturn(List.of(stored));
        when(dao.findAll()).thenReturn(List.of(stored));
        service = new WorkspaceServiceBean(dao, users, List.of(new OpenableProject(projects)));
    }

    @Test
    void itIsPersonal() {
        SavedWorkspace workspace = service.get("grace", false, 7);
        assertEquals(Map.of("layout", "Full editor"), workspace.uiState());
        assertTrue(workspace.objectAvailable());
        assertEquals(List.of(workspace), service.list("grace", false));
        assertEquals(List.of(workspace), service.list("root", true));
        assertEquals(List.of(), service.list("linus", false));
        assertThrows(NotFoundException.class, () -> service.get("linus", false, 7));
        assertThrows(NotFoundException.class, () -> service.update("linus", false, 7, "x", "PROJECT", 4, null));
        assertThrows(NotFoundException.class, () -> service.delete("linus", false, 7));
        assertThrows(NotFoundException.class, () -> service.get("grace", false, 8));
        assertThrows(UnauthorizedException.class, () -> service.list("deleted", false));
        verify(dao, never()).delete(any());
        service.delete("root", true, 7);
        verify(dao).delete(stored);
    }

    @Test
    void onlyWhatTheUserSeesCanBeOpened() {
        for (String type : List.of("SCENARIO", "USE_CASE", "AGENT", "MCP_SERVER")) {
            assertField("objectId", () -> service.create("grace", false, "x", type, 4, null));
        }
        assertField("objectId", () -> service.create("linus", false, "x", "PROJECT", 4, null));
        assertField("objectId", () -> service.update("grace", false, 7, "x", "PROJECT", 5, null));
        verify(dao, never()).save(any());
        verify(dao, never()).update(any());
    }

    @Test
    void aWorkspaceWithoutItsObjectCanStillBeChanged() {
        when(projects.isVisible("grace", false, 4)).thenReturn(false);
        SavedWorkspace changed = service.update("grace", false, 7, "Old audio", "PROJECT", 4, SCREEN);
        assertFalse(changed.objectAvailable());
        assertEquals("Old audio", changed.name());
        assertEquals(SCREEN, changed.uiState());
        assertNull(service.update("grace", false, 7, "Old audio", "PROJECT", 4, null).uiState());
    }

    @Test
    void theScreenHasALimitInBytes() {
        int rest = WorkspaceService.MAX_UI_STATE_BYTES - "{\"a\":\"\"}".length();
        service.update("grace", false, 7, "x", "PROJECT", 4, Map.of("a", "ñ".repeat(rest / 2)));
        assertField("uiState",
                () -> service.update("grace", false, 7, "x", "PROJECT", 4, Map.of("a", "ñ".repeat(rest / 2 + 1))));
    }

    private static void assertField(String field, Runnable call) {
        ValidationFailedException e = assertThrows(ValidationFailedException.class, call::run);
        assertEquals(field, e.details().get(0).field());
    }
}
