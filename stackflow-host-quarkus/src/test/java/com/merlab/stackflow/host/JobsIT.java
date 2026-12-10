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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.job.JobEventDTO;
import com.merlab.stackflow.contract.job.JobEventsDTO;
import com.merlab.stackflow.contract.job.JobExamples;
import com.merlab.stackflow.contract.job.JobResultDTO;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** {@code /jobs} (D4.2) as a black box against the running server (R5), with the job type {@code TEST_ECHO}. */
class JobsIT extends AbstractStackflowIT {

    private static final String JOBS = ApiPaths.API_BASE + ApiPaths.Jobs.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    private static JobDTO create(String body) throws Exception {
        HttpResponse<String> answer = sendJson("POST", JOBS, body, "X-Correlation-Id", "jobs-it");
        assertEquals(202, answer.statusCode(), answer.body());
        JobDTO job = JSON.readValue(answer.body(), JobDTO.class);
        assertTrue(answer.headers().firstValue("Location").orElseThrow().endsWith(JOBS + "/" + job.jobId()));
        assertEquals("jobs-it", job.correlationId());
        return job;
    }

    /** Follows the job as a client does, until it ends. */
    private static List<JobEventDTO> follow(String path, String expected) throws Exception {
        List<JobEventDTO> all = new ArrayList<>();
        long after = 0;
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        while (System.nanoTime() < end) {
            JobEventsDTO news = JSON.readValue(get(path + "/events?after=" + after).body(), JobEventsDTO.class);
            all.addAll(news.events());
            after = news.nextSequence();
            if (List.of("COMPLETED", "FAILED", "CANCELLED").contains(news.status())) {
                assertEquals(expected, news.status());
                return all;
            }
            Thread.sleep(200);
        }
        throw new AssertionError("The job has not ended within 30 seconds: " + path);
    }

    @Test
    void aJobIsFollowedToItsResult() throws Exception {
        JobDTO job = create("{\"type\":\"TEST_ECHO\",\"payload\":{\"text\":\"Hello IT\",\"seconds\":2}}");
        String path = JOBS + "/" + job.jobId();
        assertEquals(409, get(path + "/result").statusCode());
        List<JobEventDTO> events = follow(path, "COMPLETED");
        for (int i = 0; i < events.size(); i++) {
            assertEquals(i + 1, events.get(i).sequence(), "none missing, none twice");
        }
        assertEquals("STARTED", events.get(0).status());
        assertEquals("COMPLETED", events.get(events.size() - 1).status());
        JobResultDTO result = JSON.readValue(get(path + "/result").body(), JobResultDTO.class);
        assertEquals(Map.of("echo", "Hello IT"), result.result());
        assertNotNull(result.completedAt());
        assertEquals(409, send("DELETE", path).statusCode());

        PageDTO<JobDTO> page = JSON.readValue(get(JOBS + "?type=TEST_ECHO&status=COMPLETED&limit=20").body(),
                new TypeReference<PageDTO<JobDTO>>() {
                });
        assertTrue(page.items().contains(JSON.readValue(get(path).body(), JobDTO.class)));
    }

    @Test
    void aJobIsCancelled() throws Exception {
        String path = JOBS + "/" + create(JobExamples.CREATE_SLOW).jobId();
        assertEquals(202, send("DELETE", path).statusCode());
        follow(path, "CANCELLED");
        assertEquals("CANCELLED", JSON.readValue(get(path + "/result").body(), JobResultDTO.class).status());
        assertEquals(404, get(JOBS + "/42").statusCode());
        assertEquals(401, getAnonymous(JOBS).statusCode());
    }
}
