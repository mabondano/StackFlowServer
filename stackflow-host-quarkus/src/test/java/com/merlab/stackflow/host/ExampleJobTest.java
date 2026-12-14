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

import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.jobs.OrchestratorService;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A demo of the real MerLabCore as a job (E4.2): its text and its chart are stored. */
@QuarkusTest
class ExampleJobTest {

    @Inject
    OrchestratorService orchestrator;

    @Inject
    JobQueueService jobs;

    private JobResult run(String key) throws InterruptedException {
        JobId id = orchestrator.scheduleJob(JobType.ML_EXAMPLE, Map.of("key", key), null, null);
        long end = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        while (!jobs.get("admin", true, id).status().isFinal() && System.nanoTime() < end) {
            Thread.sleep(20);
        }
        return jobs.result("admin", true, id).orElseThrow();
    }

    @Test
    void theResultIsStored() throws Exception {
        Map<?, ?> result = (Map<?, ?>) run("KMeans").value();
        assertEquals(true, result.get("success"));
        assertTrue(result.get("consoleOutput").toString().length() > 20);
        assertTrue(result.get("chartHtml").toString().contains("<html"), "the Plotly page");
    }

    @Test
    void aFailureSaysWhy() throws Exception {
        JobResult failed = run("TestDLL"); // RealDataFromDB works where config/local-db.properties exists (E32.3)
        assertEquals(ErrorCode.UNPROCESSABLE_RESULT.name(), failed.errorCode());
        assertTrue(failed.errorMessage().startsWith("The demo TestDLL failed: "), failed.errorMessage()); // DLL or class
    }
}
