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
import static org.junit.jupiter.api.Assertions.assertNull;

import com.merlab.stackflow.contract.auth.MeDTO;
import com.merlab.stackflow.contract.auth.TokenDTO;
import com.merlab.stackflow.security.IssuedToken;
import com.merlab.stackflow.security.LoginResult;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link AuthMapper} (C3.2). */
class AuthMapperTest {

    private static Users grace() {
        Users user = new Users(6L, "grace", "grace.hopper@merlab.local", "$2a$10$hash");
        user.getRolesList().add(new Roles(3L, "AUDITOR"));
        user.getRolesList().add(new Roles(2L, "ANALYST"));
        return user;
    }

    @Test
    void theTokenCarriesExpiryAsIsoTextAndSortedRoles() {
        LoginResult result = new LoginResult(
                new IssuedToken("eyJhbGciOiJIUzI1NiJ9.e30.sig", Instant.parse("2026-12-09T02:42:07Z")), grace());
        TokenDTO dto = AuthMapper.toToken(result);
        assertEquals(new TokenDTO("eyJhbGciOiJIUzI1NiJ9.e30.sig", "2026-12-09T02:42:07Z",
                List.of("ANALYST", "AUDITOR")), dto);
        assertFalse(dto.toString().contains("e30.sig"), "toString hides the token");
    }

    @Test
    void meNeverCarriesThePasswordHash() {
        MeDTO me = AuthMapper.toMe(grace());
        assertEquals(new MeDTO(6, "grace", "grace.hopper@merlab.local", List.of("ANALYST", "AUDITOR")), me);
        assertFalse(me.toString().contains("$2a$"));
    }

    @Test
    void onlyABearerHeaderGivesAToken() {
        assertEquals("abc.def.ghi", AuthMapper.bearerToken("Bearer abc.def.ghi"));
        assertEquals("abc.def.ghi", AuthMapper.bearerToken("bearer  abc.def.ghi "));
        assertNull(AuthMapper.bearerToken(null));
        assertNull(AuthMapper.bearerToken(""));
        assertNull(AuthMapper.bearerToken("Bearer "));
        assertNull(AuthMapper.bearerToken("Bearer    "));
        assertNull(AuthMapper.bearerToken("Basic Z3JhY2U6eA=="));
        assertNull(AuthMapper.bearerToken("abc.def.ghi"));
    }
}
