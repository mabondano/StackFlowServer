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
package com.merlab.stackflow.application.project;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.ScenarioDao;
import com.merlab.stackflow.storage.dao.StreamDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.event.Event;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link ProjectServiceBean} (C4.2) with mocked DAOs: grace owns project 4, ada is a member, linus a stranger. */
class ProjectServiceBeanTest {

    private final Users grace = user(6, "grace");
    private final Users ada = user(7, "ada");
    private final Users linus = user(8, "linus");
    private final Projects project = new Projects("Audio filters", "FFT experiments", grace);
    private ProjectDao projects;
    private ScenarioDao scenarios;
    private UserDao users;
    private Event<EntityChangedEvent> changes;
    private ProjectServiceBean service;

    private static Users user(long id, String name) {
        return new Users(id, name, name + "@merlab.local", "hash");
    }

    @BeforeEach
    void setUp() {
        projects = mock(ProjectDao.class);
        users = mock(UserDao.class);
        for (Users user : List.of(grace, ada, linus)) {
            when(users.findByUsername(user.getUsername())).thenReturn(user);
        }
        project.setId(4L);
        project.getUsersList().add(ada);
        when(projects.findById(4L)).thenReturn(project);
        changes = mock();
        scenarios = mock(ScenarioDao.class);
        service = new ProjectServiceBean(projects, users, scenarios, mock(StreamDao.class), changes);
    }

    @Test
    void ownerMemberAndAdminSeeAProjectAStrangerDoesNot() {
        assertSame(project, service.get("grace", false, 4));
        assertSame(project, service.get("ada", false, 4));
        assertSame(project, service.get("linus", true, 4));
        assertThrows(NotFoundException.class, () -> service.get("linus", false, 4));
        assertThrows(NotFoundException.class, () -> service.get("linus", true, 5));
    }

    @Test
    void theListIsTheOwnOneOrEverythingForAnAdmin() {
        when(projects.findByOwnerOrMember(7L)).thenReturn(List.of(project));
        assertEquals(List.of(project), service.list("ada", false));
        verify(projects, never()).findAll();
        service.list("linus", true);
        verify(projects).findAll();
    }

    @Test
    void whoCreatesAProjectOwnsIt() {
        Projects created = service.create("linus", "Kernel sounds", null);
        assertSame(linus, created.getOwner());
        assertEquals("Kernel sounds", created.getName());
        verify(projects).save(created);
    }

    @Test
    void onlyOwnerAndAdminChangeAProject() {
        service.update("grace", false, 4, "Audio filters 2", null);
        assertEquals("Audio filters 2", project.getName());
        assertNull(project.getDescription());
        service.update("linus", true, 4, "Audio filters 3", "by the admin");
        assertEquals("Audio filters 3", project.getName());
        assertSame(grace, project.getOwner(), "the owner stays");
        assertThrows(ForbiddenException.class, () -> service.update("ada", false, 4, "x", null), "member");
        assertThrows(NotFoundException.class, () -> service.update("linus", false, 4, "x", null), "stranger");
        verify(projects, times(2)).update(project);
    }

    @Test
    void onlyOwnerAndAdminDeleteAProject() {
        assertThrows(ForbiddenException.class, () -> service.delete("ada", false, 4));
        assertThrows(NotFoundException.class, () -> service.delete("linus", false, 4));
        verify(projects, never()).delete(any());
        service.delete("grace", false, 4);
        service.delete("linus", true, 4);
        verify(projects, times(2)).delete(project);
        verify(scenarios, times(2)).leaveProject(4);
    }

    @Test
    void aProjectWithSignalsIsNotDeleted() {
        when(projects.hasSignals(4L)).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.delete("grace", false, 4));
        verify(projects, never()).delete(any());
    }

    @Test
    void aDescriptionTooLongForTheColumnIs400() {
        // two bytes per character in UTF-8
        String tooLong = "\u00f1".repeat(ProjectServiceBean.MAX_DESCRIPTION_BYTES / 2 + 1);
        ValidationFailedException e = assertThrows(ValidationFailedException.class,
                () -> service.create("grace", "x", tooLong));
        assertEquals("description", e.details().get(0).field());
        assertThrows(ValidationFailedException.class, () -> service.update("grace", false, 4, "x", tooLong));
        assertEquals("Audio filters", project.getName(), "unchanged");
    }

    @Test
    void aUserWhoNoLongerExistsIs401() {
        assertThrows(UnauthorizedException.class, () -> service.list("gone", false));
        assertThrows(UnauthorizedException.class, () -> service.create(null, "x", null));
    }

    @Test
    void theOwnerAddsAndRemovesMembers() {
        when(users.findById(8L)).thenReturn(linus);
        assertSame(linus, service.addMember("grace", false, 4, 8));
        assertEquals(List.of(ada, linus), service.members("grace", false, 4));
        service.removeMember("grace", false, 4, 7);
        assertEquals(List.of(linus), service.members("linus", true, 4), "an ADMIN too");
        assertThrows(NotFoundException.class, () -> service.removeMember("grace", false, 4, 7), "already gone");
        verify(projects, times(2)).update(project);
    }

    @Test
    void ownerMemberAndUnknownUserCannotBeAdded() {
        when(users.findById(6L)).thenReturn(grace);
        when(users.findById(7L)).thenReturn(ada);
        assertThrows(ConflictException.class, () -> service.addMember("grace", false, 4, 6), "the owner");
        assertThrows(ConflictException.class, () -> service.addMember("grace", false, 4, 7), "a member");
        ValidationFailedException e = assertThrows(ValidationFailedException.class,
                () -> service.addMember("grace", false, 4, 99));
        assertEquals("userId", e.details().get(0).field());
        assertEquals(List.of(ada), project.getUsersList());
    }

    @Test
    void membersAndStrangersDoNotManageMembers() {
        assertThrows(ForbiddenException.class, () -> service.members("ada", false, 4));
        assertThrows(ForbiddenException.class, () -> service.addMember("ada", false, 4, 8));
        assertThrows(ForbiddenException.class, () -> service.removeMember("ada", false, 4, 7));
        assertThrows(NotFoundException.class, () -> service.members("linus", false, 4));
    }

    /** C5.3: what the history gets. */
    @Test
    void changesAreReported() {
        when(users.findById(8L)).thenReturn(linus);
        service.addMember("grace", false, 4, 8);
        verify(changes).fire(new EntityChangedEvent("grace", "PROJECT", 4L, "UPDATE", "member linus added"));
        service.removeMember("grace", false, 4, 8);
        verify(changes).fire(new EntityChangedEvent("grace", "PROJECT", 4L, "UPDATE", "member linus removed"));
        service.delete("linus", true, 4);
        verify(changes).fire(new EntityChangedEvent("linus", "PROJECT", 4L, "DELETE", "project Audio filters deleted"));
    }
}
