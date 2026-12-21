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

import com.merlab.stackflow.security.LoginSession;
import com.merlab.stackflow.security.TokenClaims;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link TokenSecurityContext} (C3.3): name and roles from the token. */
class TokenSecurityContextTest {

    @Test
    void nameAndRolesComeFromTheToken() {
        TokenSecurityContext context = new TokenSecurityContext(
                new TokenClaims("grace", List.of("ANALYST", "AUDITOR"), Instant.parse("2026-12-09T02:42:07Z"),
                        new LoginSession(Instant.EPOCH, 0)), true);
        assertEquals("grace", context.getUserPrincipal().getName());
        assertTrue(context.isUserInRole("ANALYST"));
        assertTrue(context.isUserInRole("AUDITOR"));
        assertTrue(context.isUserInRole("VIEWER"), "included in ANALYST (RoleHierarchy)");
        assertFalse(context.isUserInRole("ADMIN"));
        assertFalse(context.isUserInRole("analyst"), "roles are case-sensitive");
        assertFalse(context.isUserInRole(null));
        assertTrue(context.isSecure());
        assertEquals("Bearer", context.getAuthenticationScheme());
    }
}
