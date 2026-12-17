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

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.common.ApiPaths;
import org.junit.jupiter.api.Test;

/** Black-box test of {@code /admin/plugins} (L1.5): upload, register, use and delete the example. */
class PluginIT extends AbstractExampleIT {

    private static final String PLUGINS = ApiPaths.API_BASE + ApiPaths.Admin.RESOURCE + ApiPaths.Admin.PLUGINS;

    @Test
    void theExampleWorksWithoutARestart() throws Exception {
        for (JsonNode old : read(200, get(PLUGINS))) {
            if (old.get("name").asText().equals("example")) {
                return; // somebody uses it here: leave it alone
            }
        }
        long file = upload(EXAMPLES.relativize(PluginResourceTest.example()).toString(), "application/java-archive");
        long plugin = 0;
        try {
            String sha256 = read(200, get(FILES + "/" + file)).get("sha256").asText();
            JsonNode enabled = read(201, sendJson("POST", PLUGINS, "{\"fileId\":\"" + file + "\",\"sha256\":\"" + sha256
                    + "\",\"enable\":true}"));
            plugin = enabled.get("id").asLong();
            assertEquals("ENABLED", enabled.get("state").asText(), enabled.toString());
            assertEquals("DISABLED", read(200, send("POST", PLUGINS + "/" + plugin + "/disable")).get("state").asText());
            assertEquals("ENABLED", read(200, send("POST", PLUGINS + "/" + plugin + "/enable")).get("state").asText());
            JsonNode result = read(200, sendJson("POST", ApiPaths.API_BASE + "/stack/evaluate",
                    "{\"expression\":\"a 2 ex.above\",\"variables\":{\"a\":{\"type\":\"SIGNAL\",\"value\":[1,3,5]}}}"));
            assertEquals(2, result.get("stack").get(0).get("value").asInt());
        } finally {
            delete(PLUGINS, plugin);
            delete(FILES, file);
        }
    }
}
