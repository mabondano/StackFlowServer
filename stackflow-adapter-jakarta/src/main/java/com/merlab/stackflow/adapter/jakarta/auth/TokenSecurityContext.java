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

import com.merlab.stackflow.security.TokenClaims;
import jakarta.ws.rs.core.SecurityContext;
import java.security.Principal;
import java.util.Set;

/**
 * The {@link SecurityContext} of a request with a valid token (C3.3): the user name and the roles come from the
 * token. {@code @RolesAllowed} (C3.4) asks {@link #isUserInRole(String)}, which follows {@link RoleHierarchy}. Pure Java (R8).
 */
public final class TokenSecurityContext implements SecurityContext {

    /** Authentication scheme of a login token. */
    public static final String BEARER = "Bearer";

    private final Principal principal;
    private final Set<String> roles;
    private final boolean secure;

    public TokenSecurityContext(TokenClaims claims, boolean secure) {
        String name = claims.username();
        this.principal = () -> name;
        this.roles = Set.copyOf(claims.roles());
        this.secure = secure;
    }

    @Override
    public Principal getUserPrincipal() {
        return principal;
    }

    @Override
    public boolean isUserInRole(String role) {
        return RoleHierarchy.allows(roles, role);
    }

    @Override
    public boolean isSecure() {
        return secure;
    }

    @Override
    public String getAuthenticationScheme() {
        return BEARER;
    }
}
