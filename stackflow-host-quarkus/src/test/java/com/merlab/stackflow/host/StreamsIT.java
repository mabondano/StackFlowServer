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

import com.merlab.stackflow.contract.alert.AlertExamples;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.stream.StreamExamples;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;

/** {@code /streams} against the running server (I1.4): create, start, feed, stop and delete. */
class StreamsIT extends AbstractExampleIT {

    private static final String STREAMS = ApiPaths.API_BASE + ApiPaths.Streams.RESOURCE;
    private static final String ALERT_RULES = ApiPaths.API_BASE + ApiPaths.AlertRules.RESOURCE;

    @Test
    void aStreamStartsAndStops() throws Exception {
        long project = read(201, sendJson("POST", PROJECTS, "{\"name\":\"it-streams\"}")).get("id").asLong();
        long stream = 0;
        try {
            read(200, sendJson("PUT", PROJECTS + "/" + project + "/pipeline",
                    Files.readString(EXAMPLES.resolve("trading-ma-ml.json"))));
            stream = read(201, sendJson("POST", STREAMS,
                    StreamExamples.CREATE.replace("\"projectId\":4", "\"projectId\":" + project))).get("id").asLong();
            String path = STREAMS + "/" + stream;
            assertEquals("RUNNING", read(200, send("POST", path + "/start")).get("state").asText());
            assertEquals(409, send("DELETE", path).statusCode());
            JobSocketClient results = JobSocketClient.connect(http, baseUrl + "/ws/streams/" + stream + "/results",
                    "Authorization", "Bearer " + token());
            JobSocketClient alerts = JobSocketClient.connect(http, baseUrl + "/ws/alerts", "Authorization",
                    "Bearer " + token());
            assertEquals(201, sendJson("POST", ALERT_RULES, AlertExamples.CREATE.replace("\"streamId\":3",
                    "\"streamId\":" + stream).replace("1.09", "1.0").replace("\"severity\"",
                            "\"signal\":\"REVIEW\",\"severity\""))
                    .statusCode());
            String prices = "{\"values\":[1.0841]},{\"values\":[1.0843]},".repeat(30);
            assertEquals(202, sendJson("POST", path + "/events",
                    "{\"points\":[" + prices.substring(0, prices.length() - 1) + "]}").statusCode());
            assertTrue(results.nextText().contains("\"windowIndex\":0"));
            results.close();
            String alert = alerts.nextText();
            assertTrue(alert.contains("\"signal\":\"REVIEW\""), alert);
            alerts.close();
            assertEquals("STOPPED", read(200, send("POST", path + "/stop")).get("state").asText());
            assertEquals(5, read(200, get(path + "/results")).get("items").get(0).get("outputs").get(0).get("value").size());
        } finally {
            delete(STREAMS, stream);
            delete(PROJECTS, project);
        }
    }
}
