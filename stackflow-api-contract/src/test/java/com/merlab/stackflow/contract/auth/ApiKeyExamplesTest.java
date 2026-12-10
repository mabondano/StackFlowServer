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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.common.ErrorDTO;
import org.junit.jupiter.api.Test;

/** Every example of {@link ApiKeyExamples} fits its DTO and is valid. */
class ApiKeyExamplesTest {

    @Test
    void everyExampleIsValid() {
        assertEquals("trading-bot", valid(ApiKeyExamples.CREATE, ApiKeyCreateDTO.class).name());
        assertEquals("2030-12-31T23:00:00Z", valid(ApiKeyExamples.CREATE_EXPIRING, ApiKeyCreateDTO.class).expiresAt());
        ApiKeyCreatedDTO created = valid(ApiKeyExamples.CREATED, ApiKeyCreatedDTO.class);
        assertTrue(created.secret().startsWith(created.key().prefix()));
        ApiKeyDTO[] list = fromJson(ApiKeyExamples.LIST, ApiKeyDTO[].class);
        assertEquals(2, list.length);
        for (ApiKeyDTO key : list) {
            assertValid(key);
        }
        assertEquals(400, valid(ApiKeyExamples.ERROR_VALIDATION, ErrorDTO.class).status());
        assertEquals(404, valid(ApiKeyExamples.ERROR_NOT_FOUND, ErrorDTO.class).status());
    }

    private static <T> T valid(String json, Class<T> type) {
        T value = fromJson(json, type);
        assertValid(value);
        return value;
    }
}
