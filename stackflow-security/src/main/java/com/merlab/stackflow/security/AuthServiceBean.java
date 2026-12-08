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

import com.merlab.stackflow.domain.error.UnauthorizedException;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.logging.Logger;

/**
 * {@link AuthService} (C3.2): {@link UserService#authenticate} checks the BCrypt hash, {@link JwtService} issues
 * and checks the token. A failed login is logged with the user name only, never with the password.
 */
@ApplicationScoped
@Transactional
public class AuthServiceBean implements AuthService {

    /** Message of a failed login: the same for an unknown user and a wrong password. */
    public static final String LOGIN_FAILED = "Invalid user name or password";

    /** Message of a missing, invalid or expired token. */
    public static final String TOKEN_INVALID = "Missing, invalid or expired token";

    private static final Logger LOG = Logger.getLogger(AuthServiceBean.class.getName());

    private final UserService users;
    private final JwtService jwt;

    @Inject
    public AuthServiceBean(UserService users, JwtService jwt) {
        this.users = users;
        this.jwt = jwt;
    }

    @Override
    public LoginResult login(String username, String password) {
        Users user = users.authenticate(username, password);
        if (user == null) {
            LOG.info(() -> "Failed login for user name '" + username + "'");
            throw new UnauthorizedException(LOGIN_FAILED);
        }
        List<String> roles = user.getRolesList().stream().map(Roles::getName).sorted().toList();
        return new LoginResult(jwt.issue(user.getUsername(), roles), user);
    }

    @Override
    public Users currentUser(String token) {
        TokenClaims claims = jwt.verify(token).orElseThrow(() -> new UnauthorizedException(TOKEN_INVALID));
        Users user = users.getUserByUsername(claims.username());
        if (user == null) {
            throw new UnauthorizedException(TOKEN_INVALID);
        }
        return user;
    }
}
