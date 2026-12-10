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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.job.JobEventsDTO;
import java.net.http.WebSocketHandshakeException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.Test;

/** {@code /ws/jobs/{jobId}} (D5.1) as a black box against the running server (R5), with {@code TEST_ECHO}. */
class JobSocketIT extends AbstractStackflowIT {

    @Test
    void theEventsArriveWhileTheJobRuns() throws Exception {
        JobDTO job = new ObjectMapper().readValue(sendJson("POST", ApiPaths.API_BASE + ApiPaths.Jobs.RESOURCE,
                "{\"type\":\"TEST_ECHO\",\"payload\":{\"seconds\":2}}").body(), JobDTO.class);
        String url = baseUrl + "/ws/jobs/" + job.jobId();

        WebSocketHandshakeException refused = assertInstanceOf(WebSocketHandshakeException.class,
                assertThrows(CompletionException.class, () -> JobSocketClient.connect(http, url)).getCause());
        assertEquals(401, refused.getResponse().statusCode());

        JobSocketClient client = JobSocketClient.connect(http, url, "Authorization", "Bearer " + token());
        List<Long> sequences = new ArrayList<>();
        int messages = 0;
        JobEventsDTO news;
        do {
            news = client.next();
            messages++;
            news.events().forEach(event -> sequences.add(event.sequence()));
        } while (!news.finished());
        assertEquals("COMPLETED", news.status());
        assertEquals(List.of(1L, 2L, 3L, 4L), sequences, "STARTED, two seconds, COMPLETED: none missing, none twice");
        assertTrue(messages > 1, "sent while it runs, not only at the end");
        assertEquals("1000 The job has ended", client.closed());
    }
}
