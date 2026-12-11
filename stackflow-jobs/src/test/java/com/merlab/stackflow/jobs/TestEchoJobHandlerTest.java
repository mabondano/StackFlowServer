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
package com.merlab.stackflow.jobs;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobEvent;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link TestEchoJobHandler} (D3.7). */
class TestEchoJobHandlerTest {

    private final ConfigProvider config = mock(ConfigProvider.class);
    private final TestEchoJobHandler echo = new TestEchoJobHandler(config, 10);
    private final List<JobEvent> events = new ArrayList<>();
    private final DefaultJobContext context = new DefaultJobContext(JobId.create(), null, "anna", events::add);

    private WorkerServiceBean worker(String switchedOn) {
        when(config.get(ConfigKeys.JOBS_TEST_ECHO)).thenReturn(switchedOn);
        return new WorkerServiceBean(List.of(echo), null, null, null, null);
    }

    @Test
    void itWorksOnlyWhenSwitchedOn() {
        assertEquals("false", ConfigKeys.defaultValue(ConfigKeys.JOBS_TEST_ECHO).orElseThrow());
        assertDoesNotThrow(() -> worker("true").validate(JobType.TEST_ECHO, Map.of()));
        WorkerServiceBean without = worker("false");
        assertThrows(CapabilityNotSupportedException.class, () -> without.validate(JobType.TEST_ECHO, Map.of()));
    }

    @Test
    void theTextComesBack() throws Exception {
        assertEquals(JobResult.success(Map.of("echo", "hi")), echo.execute(Map.of("text", "hi"), context));
        assertEquals(List.of("STARTED", "COMPLETED"), events.stream().map(JobEvent::status).toList());
        assertEquals(JobResult.success(Map.of("echo", "hello")), echo.execute(Map.of(), context));
    }

    @Test
    void itReportsEverySecond() throws Exception {
        echo.execute(Map.of("seconds", 3), context);
        assertEquals(List.of("1 of 3 seconds", "2 of 3 seconds", "3 of 3 seconds"),
                events.stream().filter(event -> event.status().equals("RUNNING")).map(JobEvent::message).toList());
    }

    @Test
    void itStopsWhenCancelled() throws Exception {
        context.requestCancel();
        echo.execute(Map.of("seconds", 60), context);
        assertTrue(context.cancellationSeen());
        assertFalse(events.stream().anyMatch(event -> event.status().equals("COMPLETED")));
    }

    @Test
    void wrongInputIsNamedFieldByField() {
        for (Object wrong : new Object[] {-1, 61, 1.5, "3"}) {
            assertEquals(List.of(new ErrorDetail("payload.seconds", "must be a whole number from 0 to 60")),
                    details(Map.of("seconds", wrong)));
        }
        assertEquals("payload.text", details(Map.of("text", 5)).get(0).field());
        assertEquals("payload.text", details(Map.of("text", "x".repeat(1001))).get(0).field());
        assertEquals(List.of(new ErrorDetail("payload.txt", "unknown field")), details(Map.of("txt", "hi")));
        assertDoesNotThrow(() -> echo.validate(Map.of("text", "hi", "seconds", 60)));
    }

    private List<ErrorDetail> details(Map<String, Object> payload) {
        return assertThrows(ValidationFailedException.class, () -> echo.validate(payload)).details();
    }
}
