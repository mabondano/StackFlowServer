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

import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.stream.StreamExamples;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;

/** {@code /streams} against the running server (I1.4): create, start, stop and delete. */
class StreamsIT extends AbstractExampleIT {

    private static final String STREAMS = ApiPaths.API_BASE + ApiPaths.Streams.RESOURCE;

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
            assertEquals("STOPPED", read(200, send("POST", path + "/stop")).get("state").asText());
            assertEquals(0, read(200, get(path + "/results")).get("total").asInt());
        } finally {
            delete(STREAMS, stream);
            delete(PROJECTS, project);
        }
    }
}
