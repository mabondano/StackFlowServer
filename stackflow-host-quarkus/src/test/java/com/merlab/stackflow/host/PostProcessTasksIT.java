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
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.job.JobExamples;
import com.merlab.stackflow.contract.job.JobResultDTO;
import com.merlab.stackflow.contract.job.PostProcessTaskDTO;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** Follow-up jobs (D6.1) as a black box against the running server (R5), with {@code TEST_ECHO}. */
class PostProcessTasksIT extends AbstractStackflowIT {

    private static final String JOBS = ApiPaths.API_BASE + ApiPaths.Jobs.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    private static PostProcessTaskDTO attach(String path, String body) throws Exception {
        HttpResponse<String> answer = sendJson("POST", path, body);
        assertEquals(201, answer.statusCode(), answer.body());
        return JSON.readValue(answer.body(), PostProcessTaskDTO.class);
    }

    @Test
    void theEndOfAJobStartsTheNextOne() throws Exception {
        JobDTO parent = JSON.readValue(sendJson("POST", JOBS,
                "{\"type\":\"TEST_ECHO\",\"payload\":{\"seconds\":2}}").body(), JobDTO.class);
        String path = JOBS + "/" + parent.jobId() + "/post-process-tasks";
        assertEquals("WAITING", attach(path, JobExamples.FOLLOW_UP).status());
        assertEquals("WAITING", attach(path, JobExamples.FOLLOW_UP_CANCELLED).status());

        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        PostProcessTaskDTO[] tasks;
        do {
            Thread.sleep(200);
            tasks = JSON.readValue(get(path).body(), PostProcessTaskDTO[].class);
        } while (("WAITING".equals(tasks[0].status()) || "WAITING".equals(tasks[1].status())) && System.nanoTime() < end);
        assertEquals("STARTED", tasks[0].status());
        assertEquals("SKIPPED", tasks[1].status());

        HttpResponse<String> result;
        do {
            result = get(JOBS + "/" + tasks[0].startedJobId() + "/result");
        } while (result.statusCode() == 409 && System.nanoTime() < end);
        assertEquals(Map.of("echo", "The first job has worked"), JSON.readValue(result.body(), JobResultDTO.class).result());
        assertTrue(getAnonymous(path).statusCode() == 401);
    }
}
