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
package com.merlab.stackflow.contract.user;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.core.type.TypeReference;
import com.merlab.stackflow.contract.auth.Roles;
import com.merlab.stackflow.contract.common.ErrorDTO;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Every example of {@link UserExamples} fits its DTO and is valid. */
class UserExamplesTest {

    @Test
    void requestExamplesAreValid() {
        UserCreateDTO create = valid(UserExamples.CREATE, UserCreateDTO.class);
        assertEquals(List.of(Roles.ANALYST), create.roles());
        assertNull(valid(UserExamples.CREATE_VIEWER, UserCreateDTO.class).roles());
        assertEquals("grace@navy.merlab.local", valid(UserExamples.UPDATE_EMAIL, UserUpdateDTO.class).email());
        assertNull(valid(UserExamples.UPDATE_PASSWORD, UserUpdateDTO.class).email());
        assertEquals(Set.of(Roles.ANALYST, Roles.AUDITOR), valid(UserExamples.ROLES, RoleAssignmentDTO.class).roles());
    }

    @Test
    void userExamplesAreValid() {
        assertEquals("grace", valid(UserExamples.USER, UserDTO.class).username());
        List<UserDTO> users = fromJson(UserExamples.USER_LIST, new TypeReference<List<UserDTO>>() { });
        assertEquals(3, users.size());
        users.forEach(u -> assertValid(u));
    }

    @Test
    void errorExamplesAreValid() {
        assertEquals(404, valid(UserExamples.ERROR_NOT_FOUND, ErrorDTO.class).status());
        assertEquals("CONFLICT", valid(UserExamples.ERROR_USERNAME_TAKEN, ErrorDTO.class).code());
        assertEquals("CONFLICT", valid(UserExamples.ERROR_EMAIL_TAKEN, ErrorDTO.class).code());
        assertEquals("CONFLICT", valid(UserExamples.ERROR_OWNS_PROJECTS, ErrorDTO.class).code());
        assertEquals(2, valid(UserExamples.ERROR_VALIDATION, ErrorDTO.class).details().size());
    }

    private static <T> T valid(String json, Class<T> type) {
        T value = fromJson(json, type);
        assertValid(value);
        return value;
    }
}
