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
package com.merlab.stackflow.contract.auth;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.common.ErrorDTO;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Every example of {@link AuthExamples} fits its DTO and is valid. */
class AuthExamplesTest {

    @Test
    void loginTokenAndMeAreValid() {
        assertEquals("admin", valid(AuthExamples.LOGIN_ADMIN, LoginDTO.class).username());
        assertEquals("grace", valid(AuthExamples.LOGIN, LoginDTO.class).username());
        TokenDTO token = valid(AuthExamples.TOKEN, TokenDTO.class);
        assertEquals(List.of(Roles.ANALYST), token.roles());
        assertEquals(3, token.token().split("\\.").length, "a JWT has three parts");
        assertEquals(6, valid(AuthExamples.ME, MeDTO.class).id());
    }

    @Test
    void errorExamplesAreValid() {
        assertEquals(401, valid(AuthExamples.ERROR_LOGIN_FAILED, ErrorDTO.class).status());
        assertEquals(401, valid(AuthExamples.ERROR_TOKEN_INVALID, ErrorDTO.class).status());
        assertEquals(403, valid(AuthExamples.ERROR_FORBIDDEN, ErrorDTO.class).status());
        assertEquals("password", valid(AuthExamples.ERROR_VALIDATION, ErrorDTO.class).details().get(0).field());
    }

    private static <T> T valid(String json, Class<T> type) {
        T value = fromJson(json, type);
        assertValid(value);
        return value;
    }
}
