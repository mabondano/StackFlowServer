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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** {@link RoleHierarchy} (C3.4) against the table of DISENO_REST_UNIFICADO Annex A.5. */
class RoleHierarchyTest {

    @ParameterizedTest
    @CsvSource({
        "VIEWER,  true,  false, false, false",
        "ANALYST, true,  true,  false, false",
        "AUDITOR, true,  false, true,  false",
        "ADMIN,   true,  true,  true,  true",
        "UNKNOWN, false, false, false, false"})
    void everyRoleIncludesWhatTheDesignSays(String role, boolean viewer, boolean analyst, boolean auditor,
            boolean admin) {
        List<String> roles = List.of(role);
        assertEquals(viewer, RoleHierarchy.allows(roles, "VIEWER"));
        assertEquals(analyst, RoleHierarchy.allows(roles, "ANALYST"));
        assertEquals(auditor, RoleHierarchy.allows(roles, "AUDITOR"));
        assertEquals(admin, RoleHierarchy.allows(roles, "ADMIN"));
    }

    @Test
    void severalRolesAddUpAndNoRoleAllowsNothing() {
        assertTrue(RoleHierarchy.allows(List.of("ANALYST", "AUDITOR"), "AUDITOR"));
        assertFalse(RoleHierarchy.allows(List.of("ANALYST", "AUDITOR"), "ADMIN"));
        assertFalse(RoleHierarchy.allows(List.of(), "VIEWER"));
        assertFalse(RoleHierarchy.allows(List.of("ADMIN"), null));
    }
}
