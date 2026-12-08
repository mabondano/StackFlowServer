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
package com.merlab.stackflow.adapter.jakarta.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.merlab.stackflow.contract.user.UserCreateDTO;
import com.merlab.stackflow.contract.user.UserDTO;
import com.merlab.stackflow.contract.user.UserUpdateDTO;
import com.merlab.stackflow.storage.entity.Roles;
import com.merlab.stackflow.storage.entity.Users;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link UserMapper} (C2.3). */
class UserMapperTest {

    @Test
    void toDtoSortsTheRolesAndNeverCarriesThePassword() {
        Users user = new Users(6L, "grace", "grace.hopper@merlab.local", "$2a$10$hash");
        user.setCreatedAt(Instant.parse("2026-12-08T18:42:07Z"));
        user.getRolesList().add(new Roles(3L, "AUDITOR"));
        user.getRolesList().add(new Roles(2L, "ANALYST"));
        UserDTO dto = UserMapper.toDTO(user);
        assertEquals(new UserDTO(6, "grace", "grace.hopper@merlab.local", List.of("ANALYST", "AUDITOR"),
                "2026-12-08T18:42:07Z"), dto);
        assertFalse(dto.toString().contains("$2a$"));
    }

    @Test
    void aNewUserWithoutRolesIsAViewer() {
        UserCreateDTO withRoles = new UserCreateDTO("grace", "grace.hopper@merlab.local", "C0bol-Compiler-1959",
                List.of("ANALYST"));
        assertEquals(List.of("ANALYST"), UserMapper.roleNames(withRoles));
        UserCreateDTO without = new UserCreateDTO("linus", "linus@merlab.local", "Penguin-Kernel-91", null);
        assertEquals(List.of("VIEWER"), UserMapper.roleNames(without));
        Users entity = UserMapper.toEntity(without);
        assertNull(entity.getId());
        assertEquals("linus", entity.getUsername());
        assertEquals("Penguin-Kernel-91", entity.getPasswordHash());
    }

    @Test
    void anUpdateLeavesOutWhatTheRequestLeavesOut() {
        Users changes = UserMapper.toEntity(6, new UserUpdateDTO("grace@navy.merlab.local", null));
        assertEquals(6L, changes.getId());
        assertNull(changes.getUsername());
        assertEquals("grace@navy.merlab.local", changes.getEmail());
        assertNull(changes.getPasswordHash());
    }
}
