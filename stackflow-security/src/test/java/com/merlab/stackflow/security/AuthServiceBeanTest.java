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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.event.Event;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link AuthServiceBean} (C3.2) with a mocked {@link UserService} and {@link JwtService}. */
class AuthServiceBeanTest {

    private static final Instant EXPIRY = Instant.parse("2026-12-09T02:42:07Z");

    private UserService users;
    private JwtService jwt;
    private Event<EntityChangedEvent> changes;
    private AuthServiceBean auth;

    @BeforeEach
    void setUp() {
        users = mock(UserService.class);
        jwt = mock(JwtService.class);
        changes = mock();
        auth = new AuthServiceBean(users, jwt, changes);
    }

    private static Users grace() {
        Users user = new Users(6L, "grace", "grace.hopper@merlab.local", "$2a$10$hash");
        user.getRolesList().add(new Roles(3L, "AUDITOR"));
        user.getRolesList().add(new Roles(2L, "ANALYST"));
        return user;
    }

    @Test
    void aGoodLoginGivesATokenWithTheSortedRoles() {
        Users grace = grace();
        IssuedToken token = new IssuedToken("eyJ.token.sig", EXPIRY);
        when(users.authenticate("grace", "C0bol-Compiler-1959")).thenReturn(grace);
        when(jwt.issue(eq("grace"), eq(List.of("ANALYST", "AUDITOR")), any())).thenReturn(token);
        LoginResult result = auth.login("grace", "C0bol-Compiler-1959");
        assertSame(token, result.token());
        assertSame(grace, result.user());
        verify(changes).fire(new EntityChangedEvent("grace", null, null, "LOGIN", null));
    }

    @Test
    void aBadLoginIs401WithTheSameMessageAndNoToken() {
        when(users.authenticate(anyString(), anyString())).thenReturn(null);
        UnauthorizedException e = assertThrows(UnauthorizedException.class, () -> auth.login("grace", "wrong"));
        assertEquals(ErrorCode.UNAUTHORIZED, e.code());
        assertEquals(AuthServiceBean.LOGIN_FAILED, e.getMessage());
        assertEquals(AuthServiceBean.LOGIN_FAILED,
                assertThrows(UnauthorizedException.class, () -> auth.login("nobody", "x")).getMessage());
        verify(jwt, never()).issue(anyString(), any(), any());
    }

    @Test
    void theNameOfTheTokenGivesItsUser() {
        Users grace = grace();
        when(users.getUserByUsername("grace")).thenReturn(grace);
        assertSame(grace, auth.currentUser("grace"));
    }

    @Test
    void noNameOrADeletedUserIs401() {
        assertEquals(AuthServiceBean.TOKEN_INVALID,
                assertThrows(UnauthorizedException.class, () -> auth.currentUser(null)).getMessage());
        assertThrows(UnauthorizedException.class, () -> auth.currentUser(" "));
        when(users.getUserByUsername("gone")).thenReturn(null);
        assertThrows(UnauthorizedException.class, () -> auth.currentUser("gone"));
        verify(users, never()).getUserByUsername(null);
    }
}
