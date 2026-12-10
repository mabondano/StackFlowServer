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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.user.UserSettingDTO;
import java.net.http.HttpResponse;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** {@code /users/me/settings} (C4.1) as a black box against the running server (R5), with the IT account. */
class UserSettingsIT extends AbstractStackflowIT {

    private static final String SETTINGS = ApiPaths.API_BASE + ApiPaths.Users.RESOURCE + ApiPaths.Users.MY_SETTINGS;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    /** There is no DELETE, so the test always uses the same key and leaves one row of the IT account. */
    @Test
    void aSettingIsSavedAndReadBack() throws Exception {
        for (String value : new String[] {"first", "second"}) {
            HttpResponse<String> saved = sendJson("PUT", SETTINGS,
                    "[{\"key\":\"it.check\",\"value\":\"" + value + "\"}]");
            assertEquals(200, saved.statusCode(), saved.body());
            UserSettingDTO[] own = Arrays.stream(JSON.readValue(get(SETTINGS).body(), UserSettingDTO[].class))
                    .filter(setting -> setting.key().equals("it.check")).toArray(UserSettingDTO[]::new);
            assertEquals(1, own.length);
            assertEquals(value, own[0].value());
            assertEquals("STRING", own[0].type());
            assertTrue(own[0].updatedAt().endsWith("Z"), own[0].updatedAt());
        }
        assertEquals(401, getAnonymous(SETTINGS).statusCode());
    }
}
