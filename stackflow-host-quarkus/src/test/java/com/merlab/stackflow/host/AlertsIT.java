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

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.alert.AlertExamples;
import com.merlab.stackflow.contract.common.ApiPaths;
import org.junit.jupiter.api.Test;

/** {@code /alert-rules} and {@code /alerts} as a black box (M1.1): waits for the next look of the server at its memory. */
class AlertsIT extends AbstractExampleIT {

    private static final String RULES = ApiPaths.API_BASE + ApiPaths.AlertRules.RESOURCE;
    private static final String ALERTS = ApiPaths.API_BASE + ApiPaths.Alerts.RESOURCE;

    /** The alert of the rule, or {@code null}. */
    private static JsonNode alert(long rule) throws Exception {
        for (JsonNode alert : read(200, get(ALERTS)).get("items")) {
            if (alert.get("ruleId").asLong() == rule) {
                return alert;
            }
        }
        return null;
    }

    @Test
    void theServerWarnsAboutItself() throws Exception {
        long rule = read(201, sendJson("POST", RULES, AlertExamples.CREATE_MEMORY)).get("id").asLong();
        try {
            String path = RULES + "/" + rule;
            assertEquals(90, read(200, get(path)).get("threshold").asInt());
            assertTrue(get(RULES).body().contains("Little memory left"));
            read(200, sendJson("PUT", path, AlertExamples.CREATE_MEMORY.replace("\"threshold\":90", "\"threshold\":0")));
            JsonNode alert = alert(rule);
            for (int i = 0; alert == null && i < 60; i++) {
                Thread.sleep(500);
                alert = alert(rule);
            }
            assertTrue(alert != null, "no alert within 30 seconds");
            assertEquals("ACKNOWLEDGED", read(200, send("PUT",
                    ALERTS + "/" + alert.get("id").asLong() + "/ack")).get("state")
                    .asText());
        } finally {
            delete(RULES, rule);
        }
    }
}
