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
package com.merlab.stackflow.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.dao.ApiKeyDao;
import com.merlab.stackflow.storage.dao.JobQueueDao;
import com.merlab.stackflow.storage.dao.ModelDao;
import com.merlab.stackflow.storage.dao.ProjectDao;
import com.merlab.stackflow.storage.dao.RoleDao;
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.dao.DatasetDao;
import com.merlab.stackflow.storage.dao.DbConnectionDao;
import com.merlab.stackflow.storage.dao.ScenarioDao;
import com.merlab.stackflow.storage.dao.StreamDao;
import com.merlab.stackflow.storage.dao.SignalDao;
import com.merlab.stackflow.storage.dao.SignalGroupDao;
import com.merlab.stackflow.storage.dao.StoredFileDao;
import com.merlab.stackflow.storage.dao.UserSettingDao;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.event.Event;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mindrot.jbcrypt.BCrypt;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** {@link UserServiceBean} (C2.2, roles in C2.3) with mocked DAOs. */
@ExtendWith(MockitoExtension.class)
class UserServiceBeanTest {

    private static final String PASSWORD = "Gr4ce-Hopper!";

    @Mock
    UserDao userDao;

    @Mock
    RoleDao roleDao;

    @Mock
    ApiKeyDao apiKeyDao;

    @Mock
    UserSettingDao settingDao;

    @Mock
    SignalDao signalDao;

    @Mock
    StoredFileDao fileDao;

    @Mock
    SignalGroupDao groupDao;

    @Mock
    DatasetDao datasetDao;

    @Mock
    ModelDao modelDao;

    @Mock
    DbConnectionDao connectionDao;

    @Mock
    JobQueueDao jobDao;

    @Mock
    ScenarioDao scenarioDao;

    @Mock
    StreamDao streamDao;

    @Mock
    ProjectDao projectDao;

    @Mock
    Event<EntityChangedEvent> changes;

    @Mock
    Event<SessionsEnded> sessions;

    UserServiceBean service;

    @BeforeEach
    void setUp() {
        service = new UserServiceBean(userDao, roleDao, apiKeyDao, settingDao, projectDao, signalDao, fileDao,
                groupDao, datasetDao, modelDao, connectionDao, jobDao, scenarioDao, streamDao, changes, sessions);
    }

    private Roles role(long id, String name) {
        Roles role = new Roles(id, name);
        when(roleDao.findByName(name)).thenReturn(role);
        return role;
    }

    private static List<String> roleNames(Users user) {
        return user.getRolesList().stream().map(Roles::getName).toList();
    }

    private static Users stored(long id, String username, String password) {
        return new Users(id, username, username + "@merlab.local", BCrypt.hashpw(password, BCrypt.gensalt(4)));
    }

    @Test
    void registerHashesThePasswordAndSaves() {
        Users user = new Users(null, "grace", "grace@merlab.local", PASSWORD);
        Users result = service.registerUser(user);
        assertSame(user, result);
        assertTrue(result.getPasswordHash().startsWith("$2a$"));
        assertTrue(BCrypt.checkpw(PASSWORD, result.getPasswordHash()));
        verify(userDao).save(user);
    }

    @Test
    void aTakenUsernameIs409() {
        when(userDao.findByUsername("grace")).thenReturn(stored(7, "grace", "x"));
        ConflictException e = assertThrows(ConflictException.class,
                () -> service.registerUser(new Users(null, "grace", "other@merlab.local", PASSWORD)));
        assertEquals(ErrorCode.CONFLICT, e.code());
        assertEquals(409, e.code().httpStatus());
        verify(userDao, never()).save(any());
    }

    @Test
    void aTakenEmailIs409() {
        when(userDao.findByEmail("grace@merlab.local")).thenReturn(stored(7, "grace", "x"));
        assertThrows(ConflictException.class,
                () -> service.registerUser(new Users(null, "grace2", "grace@merlab.local", PASSWORD)));
        verify(userDao, never()).save(any());
    }

    @Test
    void anUnknownIdIs404() {
        NotFoundException e = assertThrows(NotFoundException.class, () -> service.getUserById(99L));
        assertEquals(404, e.code().httpStatus());
        assertThrows(NotFoundException.class, () -> service.updateUser("admin", new Users(99L, "x", "x@merlab.local", "")));
    }

    @Test
    void getByIdByNameAndList() {
        Users ada = stored(3, "ada", "x");
        when(userDao.findById(3L)).thenReturn(ada);
        when(userDao.findByUsername("ada")).thenReturn(ada);
        when(userDao.findAll()).thenReturn(List.of(ada));
        assertSame(ada, service.getUserById(3L));
        assertSame(ada, service.getUserByUsername("ada"));
        assertNull(service.getUserByUsername("nobody"));
        assertEquals(List.of(ada), service.listUsers());
    }

    @Test
    void updateKeepsTheUsernameRolesAndOldHashWithoutNewPassword() {
        Users existing = stored(3, "ada", PASSWORD);
        existing.getRolesList().add(new Roles(2L, "ANALYST"));
        String oldHash = existing.getPasswordHash();
        when(userDao.findById(3L)).thenReturn(existing);
        Users result = service.updateUser("admin", new Users(3L, "renamed", "ada.lovelace@merlab.local", ""));
        assertSame(existing, result);
        assertEquals("ada", result.getUsername());
        assertEquals("ada.lovelace@merlab.local", result.getEmail());
        assertEquals(oldHash, result.getPasswordHash());
        assertEquals(List.of("ANALYST"), roleNames(result));
        verify(userDao).update(existing);
    }

    @Test
    void updateWithoutEmailKeepsTheEmailAndHashesANewPassword() {
        Users existing = stored(3, "ada", PASSWORD);
        String oldHash = existing.getPasswordHash();
        when(userDao.findById(3L)).thenReturn(existing);
        Users result = service.updateUser("admin", new Users(3L, null, null, "N3w-Passw0rd"));
        assertEquals("ada@merlab.local", result.getEmail());
        assertNotEquals(oldHash, result.getPasswordHash());
        assertTrue(BCrypt.checkpw("N3w-Passw0rd", result.getPasswordHash()));
    }

    @Test
    void updateToTheEmailOfAnotherUserIs409() {
        when(userDao.findById(3L)).thenReturn(stored(3, "ada", PASSWORD));
        when(userDao.findByEmail("grace@merlab.local")).thenReturn(stored(7, "grace", "x"));
        assertThrows(ConflictException.class,
                () -> service.updateUser("admin", new Users(3L, "ada", "grace@merlab.local", "")));
        verify(userDao, never()).update(any());
    }

    @Test
    void registerWithRolesStoresThemOnceEach() {
        role(2, "ANALYST");
        role(3, "AUDITOR");
        Users user = new Users(null, "grace", "grace@merlab.local", PASSWORD);
        Users result = service.registerUser("admin", user, List.of("ANALYST", "AUDITOR", "ANALYST"));
        assertEquals(List.of("ANALYST", "AUDITOR"), roleNames(result));
        verify(userDao).save(user);
    }

    @Test
    void anUnknownRoleIs400AndNothingIsSaved() {
        ValidationFailedException e = assertThrows(ValidationFailedException.class,
                () -> service.registerUser("admin",
                        new Users(null, "grace", "grace@merlab.local", PASSWORD), List.of("ROOT")));
        assertEquals(400, e.code().httpStatus());
        verify(userDao, never()).save(any());
    }

    @Test
    void assignRolesReplacesAllRoles() {
        Users existing = stored(3, "ada", PASSWORD);
        existing.getRolesList().add(new Roles(4L, "VIEWER"));
        when(userDao.findById(3L)).thenReturn(existing);
        role(1, "ADMIN");
        Users result = service.assignRoles("admin", 3L, List.of("ADMIN"));
        assertEquals(List.of("ADMIN"), roleNames(result));
        verify(userDao).update(existing);
        assertThrows(NotFoundException.class, () -> service.assignRoles("admin", 99L, List.of("ADMIN")));
    }

    @Test
    void deleteRemovesAnExistingUserAndIgnoresAnUnknownOne() {
        Users ada = stored(3, "ada", "x");
        when(userDao.findById(3L)).thenReturn(ada);
        service.deleteUser("admin", 3L);
        verify(apiKeyDao).deleteByUser(3L);
        verify(settingDao).deleteByUser(3L);
        verify(signalDao).keepWithoutOwner(3L);
        verify(fileDao).keepWithoutOwner(3L);
        verify(datasetDao).keepWithoutOwner(3L);
        verify(modelDao).keepWithoutOwner(3L);
        verify(groupDao).deleteByUser(3L);
        verify(connectionDao).deleteByUser(3L);
        verify(jobDao).keepWithoutOwner(3L);
        verify(scenarioDao).deleteWithoutProject(3L);
        verify(projectDao).removeMember(3L);
        verify(userDao).delete(ada);
        service.deleteUser("admin", 99L);
        verify(userDao, never()).delete(new Users(99L));
    }

    @Test
    void aUserWhoOwnsProjectsIsNotDeleted() {
        Users ada = stored(3, "ada", "x");
        when(userDao.findById(3L)).thenReturn(ada);
        when(projectDao.countByOwner(3L)).thenReturn(2L);
        assertThrows(ConflictException.class, () -> service.deleteUser("admin", 3L));
        verify(userDao, never()).delete(ada);
        verify(apiKeyDao, never()).deleteByUser(3L);
    }

    @Test
    void authenticateChecksTheBcryptHash() {
        Users ada = stored(3, "ada", PASSWORD);
        when(userDao.findByUsername("ada")).thenReturn(ada);
        assertSame(ada, service.authenticate("ada", PASSWORD));
        assertNull(service.authenticate("ada", "wrong"));
        assertNull(service.authenticate("ada", null));
        assertNull(service.authenticate("nobody", PASSWORD));
    }

    /** C5.3: what the history gets; never the password. */
    @Test
    void changesAreReported() {
        Users ada = new Users(3L, "ada", "ada@merlab.local", "hash");
        when(userDao.findById(3L)).thenReturn(ada);
        role(4, "ADMIN");
        service.updateUser("admin", new Users(3L, null, "ada.l@merlab.local", "N3w-Passw0rd"));
        verify(changes).fire(new EntityChangedEvent("admin", "USER", 3L, "UPDATE",
                "e-mail and password of user ada changed"));
        service.assignRoles("admin", 3L, List.of("ADMIN"));
        verify(changes).fire(new EntityChangedEvent("admin", "USER", 3L, "UPDATE", "roles of user ada are now ADMIN"));
        service.deleteUser("admin", 3L);
        verify(changes).fire(new EntityChangedEvent("admin", "USER", 3L, "DELETE", "user ada deleted"));
    }
}
