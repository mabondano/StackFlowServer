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
import java.util.Collection;
import java.util.Set;

/**
 * What a role includes (C3.4, DISENO_REST_UNIFICADO Annex A.5): ANALYST and AUDITOR can do everything VIEWER can,
 * ADMIN can do everything. So {@code @RolesAllowed} names only the minimum role of an endpoint, as the tables of
 * the design do. Pure Java (R8).
 */
public final class RoleHierarchy {

    private RoleHierarchy() {
    }

    /** {@code true} if one of the roles of the user is the needed role or includes it. */
    public static boolean allows(Collection<String> userRoles, String needed) {
        return needed != null && userRoles.stream().anyMatch(role -> included(role).contains(needed));
    }

    private static Set<String> included(String role) {
        return switch (role) {
            case Roles.ADMIN -> Set.of(Roles.ADMIN, Roles.ANALYST, Roles.AUDITOR, Roles.VIEWER);
            case Roles.ANALYST -> Set.of(Roles.ANALYST, Roles.VIEWER);
            case Roles.AUDITOR -> Set.of(Roles.AUDITOR, Roles.VIEWER);
            case Roles.VIEWER -> Set.of(Roles.VIEWER);
            default -> Set.of();
        };
    }
}
