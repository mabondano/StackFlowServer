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
package com.merlab.stackflow.adapter.jakarta.auth;

import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.domain.error.ForbiddenException;
import com.merlab.stackflow.security.AuthService;
import com.merlab.stackflow.adapter.jakarta.auth.RoleHierarchy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;
import java.util.List;

/** The rights of the user of a WebSocket (D5.1); its threads belong to no HTTP request. */
@ApplicationScoped
@ActivateRequestContext
public class SocketUsers {

    private final AuthService auth;

    @Inject
    public SocketUsers(AuthService auth) {
        this.auth = auth;
    }

    /**
     * Checks the user as the REST API does. The roles are the ones stored now.
     *
     * @param role the least the endpoint needs
     * @return whether the user is an ADMIN
     * @throws com.merlab.stackflow.domain.error.UnauthorizedException if the user does not exist (any more)
     * @throws ForbiddenException                                      without the role
     */
    public boolean isAdmin(String username, String role) {
        List<String> roles = auth.currentUser(username).getRolesList().stream()
                .map(com.merlab.stackflow.storage.entity.Roles::getName).toList();
        if (!RoleHierarchy.allows(roles, role)) {
            throw new ForbiddenException("Your role does not allow this call");
        }
        return RoleHierarchy.allows(roles, Roles.ADMIN);
    }
}
