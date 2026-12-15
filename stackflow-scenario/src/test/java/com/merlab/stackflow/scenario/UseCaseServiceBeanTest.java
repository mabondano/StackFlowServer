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
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.application.project.ProjectService;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.scenario.UseCaseContent.Operation;
import com.merlab.stackflow.scenario.UseCaseContent.Reference;
import com.merlab.stackflow.storage.dao.UseCaseDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.UseCases;
import com.merlab.stackflow.storage.entity.Users;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

/** {@link UseCaseServiceBean} (GSM8.2): ada sees project 4 and scenario 6; use case 2 is hers. */
class UseCaseServiceBeanTest {

    private static final Reference PROJECT = new Reference("PROJECT", 4, "indicators");
    private static final Reference SCENARIO = new Reference("SCENARIO", 6, null);
    private static final List<Operation> OPERATIONS = List.of(new Operation("Compare results", Map.of("tolerance", 0.001)),
            new Operation("Tell me", null));

    private final UseCaseDao dao = mock(UseCaseDao.class);
    private final ProjectService projects = mock(ProjectService.class);
    private final ScenarioManager scenarios = mock(ScenarioManager.class);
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
        service = new UseCaseServiceBean(dao, users, projects, scenarios);
    }

    private static UseCases useCase(Users user) {
        UseCases useCase = spy(new UseCases(user));
        when(useCase.getId()).thenReturn(2L);
        return useCase;
    }

    private static UseCaseContent content(Reference... references) {
        return new UseCaseContent("Markets", "Two markets", List.of(references), OPERATIONS);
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
        assertNull(service.update("ada", false, 2, new UseCaseContent("Empty", null, List.of(), List.of())).content()
                .description());
        assertNull(stored.getOperationsJson());
    }

    @Test
    void onlyWhatTheUserSees() {
        for (Reference wrong : List.of(new Reference("PROJECT", 5, null), new Reference("SCENARIO", 4, null),
                new Reference("USE_CASE", 2, null))) {
            ValidationFailedException e = assertThrows(ValidationFailedException.class,
                    () -> service.create("ada", false, content(PROJECT, wrong)));
            assertEquals("references[1].id", e.details().get(0).field());
        }
        verify(dao, never()).save(any());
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
