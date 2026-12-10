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
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.admin.HistoryDTO;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.PageDTO;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

/** {@code /history} (C5.4) as a black box against the running server (R5): a real change appears in it. */
class HistoryIT extends AbstractStackflowIT {

    private static final String HISTORY = ApiPaths.API_BASE + ApiPaths.History.RESOURCE;
    private static final String ENTRY = ApiPaths.API_BASE + ApiPaths.Admin.RESOURCE + ApiPaths.Admin.CONFIG
            + "/it.history";

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void aChangeAppearsInTheHistory() throws Exception {
        assertEquals(200, sendJson("PUT", ENTRY, "{\"key\":\"it.history\",\"value\":\"1\"}").statusCode());
        assertEquals(204, send("DELETE", ENTRY).statusCode());
        HttpResponse<String> response = get(HISTORY + "?entity=CONFIG&limit=2");
        assertEquals(200, response.statusCode(), response.body());
        PageDTO<HistoryDTO> page = JSON.readValue(response.body(), new TypeReference<PageDTO<HistoryDTO>>() {
        });
        HistoryDTO newest = page.items().get(0);
        assertEquals("configuration it.history deleted", newest.description());
        assertEquals("DELETE", newest.action());
        assertNotNull(newest.userId());
        assertEquals("CREATE", page.items().get(1).action());
        assertEquals(401, getAnonymous(HISTORY).statusCode());
    }
}
