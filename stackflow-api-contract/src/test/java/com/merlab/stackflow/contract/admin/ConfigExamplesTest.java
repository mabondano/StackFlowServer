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
package com.merlab.stackflow.contract.admin;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.common.ErrorDTO;
import org.junit.jupiter.api.Test;

/** Every example of {@link ConfigExamples} fits its DTO and is valid. */
class ConfigExamplesTest {

    @Test
    void everyExampleIsValid() {
        String key = "stackflow.cors.origins";
        assertEquals(key, valid(ConfigExamples.SAVE_CORS, ConfigEntryDTO.class).key());
        assertEquals(key, valid(ConfigExamples.SAVE_CORS_TWO, ConfigEntryDTO.class).key());
        assertEquals(key, valid(ConfigExamples.ENTRY, ConfigEntryDTO.class).key());
        ConfigEntryDTO[] list = fromJson(ConfigExamples.LIST, ConfigEntryDTO[].class);
        assertValid(list[0]);
        assertEquals(400, valid(ConfigExamples.ERROR_KEY_MISMATCH, ErrorDTO.class).status());
        assertEquals(400, valid(ConfigExamples.ERROR_SECRET, ErrorDTO.class).status());
        assertEquals(404, valid(ConfigExamples.ERROR_NOT_FOUND, ErrorDTO.class).status());
    }

    private static <T> T valid(String json, Class<T> type) {
        T value = fromJson(json, type);
        assertValid(value);
        return value;
    }
}
