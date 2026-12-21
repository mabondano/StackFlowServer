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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.history.EntityChangedEvent;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.logging.Logger;

/**
 * {@link AuthService} (C3.2): {@link UserService#authenticate} checks the BCrypt hash, {@link JwtService} issues
 * and checks the token (C3.3: in the {@code AuthFilter}). A failed login is logged with the user name only, never with the password.
 */
@ApplicationScoped
@Transactional
public class AuthServiceBean implements AuthService {

    /** Message of a failed login: the same for an unknown user and a wrong password. */
    public static final String LOGIN_FAILED = "Invalid user name or password";

    /** Message of a missing, invalid or expired token. */
    public static final String TOKEN_INVALID = "Missing, invalid or expired token";

    /** Message when a login cannot be renewed any more. */
    public static final String LOGIN_TOO_OLD = "The login is too old to renew it; log in again";

    private static final Logger LOG = Logger.getLogger(AuthServiceBean.class.getName());

    private final UserService users;
    private final JwtService jwt;
    private final Event<EntityChangedEvent> changes;

    @Inject
    public AuthServiceBean(UserService users, JwtService jwt, Event<EntityChangedEvent> changes) {
        this.users = users;
        this.jwt = jwt;
        this.changes = changes;
    }

    @Override
    public LoginResult login(String username, String password) {
        Users user = users.authenticate(username, password);
        if (user == null) {
            LOG.info(() -> "Failed login for user name '" + username + "'");
            throw new UnauthorizedException(LOGIN_FAILED);
        }
        LoginResult result = start(user);
        changes.fire(new EntityChangedEvent(user.getUsername(), null, null, EntityChangedEvent.LOGIN, null));
        return result;
    }

    @Override
    public LoginResult refresh(String token) {
        TokenClaims old = jwt.verify(token).orElseThrow(() -> new UnauthorizedException(TOKEN_INVALID));
        Users user = currentUser(old.username());
        if (old.session().sessionsFrom() < user.getSessionsFrom()) { // changed a moment ago on another server
            throw new UnauthorizedException(TOKEN_INVALID);
        }
        try {
            return new LoginResult(jwt.issue(user.getUsername(), roles(user), old.session()), user);
        } catch (IllegalArgumentException e) {
            throw new UnauthorizedException(LOGIN_TOO_OLD);
        }
    }

    @Override
    public LoginResult changePassword(String username, String current, String replacement) {
        Users user = users.authenticate(username, current);
        if (user == null) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("currentPassword", "is not your password")));
        }
        Users change = new Users(user.getId());
        change.setPasswordHash(replacement);
        return start(users.updateUser(username, change));
    }

    private LoginResult start(Users user) {
        return new LoginResult(jwt.issue(user.getUsername(), roles(user),
                new LoginSession(Instant.now(), user.getSessionsFrom())), user);
    }

    private static List<String> roles(Users user) {
        return user.getRolesList().stream().map(Roles::getName).sorted().toList();
    }

    @Override
    public Users currentUser(String username) {
        Users user = username == null || username.isBlank() ? null : users.getUserByUsername(username);
        if (user == null) {
            throw new UnauthorizedException(TOKEN_INVALID);
        }
        return user;
    }
}
