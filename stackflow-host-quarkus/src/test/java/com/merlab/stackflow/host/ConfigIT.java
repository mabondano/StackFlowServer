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
import com.merlab.stackflow.contract.admin.ConfigEntryDTO;
import com.merlab.stackflow.contract.common.ApiPaths;
import java.net.http.HttpResponse;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** {@code /admin/config} (C5.2) as a black box against the running server (R5), with a key nobody uses. */
class ConfigIT extends AbstractStackflowIT {

    private static final String CONFIG = ApiPaths.API_BASE + ApiPaths.Admin.RESOURCE + ApiPaths.Admin.CONFIG;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void theLifeOfAnEntry() throws Exception {
        String path = CONFIG + "/it.check";
        HttpResponse<String> saved = sendJson("PUT", path, "{\"key\":\"it.check\",\"value\":\"42\",\"type\":\"NUMBER\"}");
        try {
            assertEquals(200, saved.statusCode(), saved.body());
            ConfigEntryDTO entry = JSON.readValue(saved.body(), ConfigEntryDTO.class);
            assertEquals("42", entry.value());
            assertTrue(Arrays.asList(JSON.readValue(get(CONFIG).body(), ConfigEntryDTO[].class)).contains(entry));
        } finally {
            assertEquals(204, send("DELETE", path).statusCode());
        }
        assertEquals(404, send("DELETE", path).statusCode());
        assertEquals(401, getAnonymous(CONFIG).statusCode());
    }
}
