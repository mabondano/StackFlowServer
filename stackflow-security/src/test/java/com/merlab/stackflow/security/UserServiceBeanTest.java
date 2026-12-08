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
import com.merlab.stackflow.storage.dao.UserDao;
import com.merlab.stackflow.storage.entity.Users;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mindrot.jbcrypt.BCrypt;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** {@link UserServiceBean} (C2.2) with a mocked {@link UserDao}. */
@ExtendWith(MockitoExtension.class)
class UserServiceBeanTest {

    private static final String PASSWORD = "Gr4ce-Hopper!";

    @Mock
    UserDao userDao;

    UserServiceBean service;

    @BeforeEach
    void setUp() {
        service = new UserServiceBean(userDao);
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
        assertThrows(NotFoundException.class, () -> service.updateUser(new Users(99L, "x", "x@merlab.local", "")));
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
    void updateKeepsTheUsernameAndTheOldHashWithoutNewPassword() {
        Users existing = stored(3, "ada", PASSWORD);
        when(userDao.findById(3L)).thenReturn(existing);
        Users changes = new Users(3L, "renamed", "ada.lovelace@merlab.local", "");
        Users result = service.updateUser(changes);
        assertEquals("ada", result.getUsername());
        assertEquals("ada.lovelace@merlab.local", result.getEmail());
        assertEquals(existing.getPasswordHash(), result.getPasswordHash());
        verify(userDao).update(changes);
    }

    @Test
    void updateHashesANewPassword() {
        Users existing = stored(3, "ada", PASSWORD);
        when(userDao.findById(3L)).thenReturn(existing);
        when(userDao.findByEmail("ada@merlab.local")).thenReturn(existing);
        Users result = service.updateUser(new Users(3L, "ada", "ada@merlab.local", "N3w-Passw0rd"));
        assertNotEquals(existing.getPasswordHash(), result.getPasswordHash());
        assertTrue(BCrypt.checkpw("N3w-Passw0rd", result.getPasswordHash()));
    }

    @Test
    void updateToTheEmailOfAnotherUserIs409() {
        when(userDao.findById(3L)).thenReturn(stored(3, "ada", PASSWORD));
        when(userDao.findByEmail("grace@merlab.local")).thenReturn(stored(7, "grace", "x"));
        assertThrows(ConflictException.class,
                () -> service.updateUser(new Users(3L, "ada", "grace@merlab.local", "")));
        verify(userDao, never()).update(any());
    }

    @Test
    void deleteRemovesAnExistingUserAndIgnoresAnUnknownOne() {
        Users ada = stored(3, "ada", "x");
        when(userDao.findById(3L)).thenReturn(ada);
        service.deleteUser(3L);
        verify(userDao).delete(ada);
        service.deleteUser(99L);
        verify(userDao, never()).delete(new Users(99L));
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
}
