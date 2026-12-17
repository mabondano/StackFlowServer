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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.job.JobDTO;
import com.merlab.stackflow.contract.job.JobResultDTO;
import com.merlab.stackflow.contract.job.ScheduleDTO;
import com.merlab.stackflow.contract.job.ScheduleExamples;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** {@code /schedules} (D6.4) as a black box against the running server (R5): waits up to a minute for the real timer. */
class SchedulesIT extends AbstractStackflowIT {

    private static final String SCHEDULES = ApiPaths.API_BASE + ApiPaths.Schedules.RESOURCE;
    private static final String JOBS = ApiPaths.API_BASE + ApiPaths.Jobs.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    private static ScheduleDTO schedule(int status, HttpResponse<String> answer) throws Exception {
        assertEquals(status, answer.statusCode(), answer.body());
        return JSON.readValue(answer.body(), ScheduleDTO.class);
    }

    @Test
    void theTimerStartsAJob() throws Exception {
        ScheduleDTO created = schedule(201, sendJson("POST", SCHEDULES, ScheduleExamples.CREATE_EVERY_MINUTE));
        String path = SCHEDULES + "/" + created.id();
        try {
            assertNull(created.lastFireAt());
            assertNotNull(created.nextFireAt());
            long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(70);
            ScheduleDTO now;
            do {
                Thread.sleep(500);
                now = schedule(200, get(path));
            } while (now.lastFireAt() == null && System.nanoTime() < end);
            assertNotNull(now.lastFireAt(), "no job within a minute");

            PageDTO<JobDTO> page = JSON.readValue(get(JOBS + "?type=TEST_ECHO").body(),
                    new TypeReference<PageDTO<JobDTO>>() {
            });
            JobDTO job = page.items().stream().filter(one -> ("schedule-" + created.id()).equals(one.correlationId()))
                    .findFirst().orElseThrow();
            HttpResponse<String> result;
            do {
                result = get(JOBS + "/" + job.jobId() + "/result");
            } while (result.statusCode() == 409 && System.nanoTime() < end);
            assertEquals(Map.of("echo", "One more minute"), JSON.readValue(result.body(), JobResultDTO.class).result());

            assertTrue(get(SCHEDULES).body().contains("\"id\":" + created.id()));
            schedule(200, sendJson("PUT", path, ScheduleExamples.UPDATE));
            assertNull(schedule(200, send("POST", path + "/pause")).nextFireAt());
            assertNotNull(schedule(200, send("POST", path + "/resume")).nextFireAt());
        } finally {
            assertEquals(204, send("DELETE", path).statusCode());
        }
        assertEquals(404, get(path).statusCode());
    }
}
