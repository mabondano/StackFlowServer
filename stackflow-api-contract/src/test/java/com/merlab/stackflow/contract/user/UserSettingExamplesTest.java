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

import com.merlab.stackflow.contract.common.ErrorDTO;
import org.junit.jupiter.api.Test;

/** Every example of {@link UserSettingExamples} fits its DTO and is valid. */
class UserSettingExamplesTest {

    @Test
    void everyExampleIsValid() {
        assertEquals("{\"columns\":3}", settings(UserSettingExamples.SAVE, 4)[3].value());
        assertEquals("ui.language", settings(UserSettingExamples.SAVE_ONE, 1)[0].key());
        assertEquals("charts.max-points", settings(UserSettingExamples.LIST, 4)[0].key());
        ErrorDTO error = fromJson(UserSettingExamples.ERROR_VALIDATION, ErrorDTO.class);
        assertValid(error);
        assertEquals(400, error.status());
    }

    private static UserSettingDTO[] settings(String json, int size) {
        UserSettingDTO[] settings = fromJson(json, UserSettingDTO[].class);
        assertEquals(size, settings.length);
        for (UserSettingDTO setting : settings) {
            assertValid(setting);
        }
        return settings;
    }
}
