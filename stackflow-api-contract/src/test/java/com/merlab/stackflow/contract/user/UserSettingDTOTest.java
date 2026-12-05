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
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.core.type.TypeReference;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UserSettingDTOTest {

    private static final TypeReference<List<UserSettingDTO>> SETTINGS = new TypeReference<>() {
    };

    private static UserSettingDTO theme() {
        return new UserSettingDTO("ui.theme", "dark", "STRING", "2026-12-05T12:00:00Z");
    }

    @Test
    void roundTripKeepsAllFields() {
        assertEquals(theme(), roundTrip(theme(), UserSettingDTO.class));
    }

    @Test
    void listRoundTripKeepsOrderAndTypes() {
        List<UserSettingDTO> settings = List.of(theme(),
                new UserSettingDTO("charts.max-points", "5000", "NUMBER", null),
                new UserSettingDTO("trading.demo_only", "true", "BOOLEAN", null),
                new UserSettingDTO("dashboard.layout", "{\"cols\":3}", "JSON", null));
        assertEquals(settings, roundTrip(settings, SETTINGS));
        settings.forEach(s -> assertValid(s));
    }

    @Test
    void requestWithoutTypeOrTimestampIsValid() {
        UserSettingDTO request = fromJson("{\"key\":\"ui.language\",\"value\":\"es\"}", UserSettingDTO.class);
        assertEquals(new UserSettingDTO("ui.language", "es", null, null), request);
        assertEquals("{\"key\":\"ui.language\",\"value\":\"es\"}", toJson(request));
        assertValid(request);
    }

    @Test
    void keyIsRequiredAndRestricted() {
        assertEquals(Set.of("key"), violatedFields(new UserSettingDTO("", "x", null, null)));
        assertEquals(Set.of("key"), violatedFields(new UserSettingDTO("ui theme", "x", null, null)));
        assertEquals(Set.of("key"), violatedFields(new UserSettingDTO("k".repeat(101), "x", null, null)));
        assertValid(new UserSettingDTO("k".repeat(100), null, null, null));
    }

    @Test
    void unknownTypeIsRejected() {
        assertEquals(Set.of("type"), violatedFields(new UserSettingDTO("ui.theme", "dark", "TEXT", null)));
    }
}
