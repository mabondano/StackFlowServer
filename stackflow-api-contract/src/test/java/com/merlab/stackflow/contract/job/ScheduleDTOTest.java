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
package com.merlab.stackflow.contract.job;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ScheduleDTOTest {

    private static ScheduleDTO nightlyRetrain() {
        return new ScheduleDTO(2L, "nightly retrain", "30 2 * * *", JobTypes.MODELFORGE_TRAIN, Map.of("modelId", 5), true,
                null, "2026-12-06T02:30:00Z");
    }

    private static ScheduleDTO withCron(String cron) {
        return ScheduleDTO.request("s", cron, JobTypes.TEST_ECHO, null);
    }

    @Test
    void readsTheDocumentedJsonShape() {
        String json = "{\"id\":2,\"name\":\"nightly retrain\",\"cron\":\"30 2 * * *\",\"jobType\":\"MODELFORGE_TRAIN\","
                + "\"payload\":{\"modelId\":5},\"enabled\":true,\"nextFireAt\":\"2026-12-06T02:30:00Z\"}";
        assertEquals(nightlyRetrain(), fromJson(json, ScheduleDTO.class));
        assertEquals(json, toJson(nightlyRetrain()));
    }

    @Test
    void roundTripKeepsAllFields() {
        ScheduleDTO paused = new ScheduleDTO(3L, "market open", "0 9 * * MON-FRI", JobTypes.DATA_IMPORT, null, false,
                "2026-12-04T09:00:00Z", null);
        assertEquals(paused, roundTrip(paused, ScheduleDTO.class));
        assertValid(paused);
    }

    @Test
    void requestNeedsOnlyNameCronAndJobTypeAndIsActive() {
        ScheduleDTO request = fromJson("{\"name\":\"ping\",\"cron\":\"*/5 * * * *\",\"jobType\":\"TEST_ECHO\"}",
                ScheduleDTO.class);
        assertEquals(ScheduleDTO.request("ping", "*/5 * * * *", JobTypes.TEST_ECHO, null), request);
        assertValid(request);
        assertTrue(request.active());
        assertFalse(new ScheduleDTO(1L, "p", "* * * * *", JobTypes.TEST_ECHO, null, false, null, null).active());
    }

    @Test
    void commonCronExpressionsHaveTheRightShape() {
        for (String cron : new String[] {"* * * * *", "0 6 * * 1-5", "*/15 8-18 * * MON-FRI", "0 0 1,15 * ?",
                "30 2 * JAN,JUL SUN"}) {
            assertValid(withCron(cron));
        }
    }

    @Test
    void cronWithWrongShapeIsRejected() {
        for (String cron : new String[] {"* * * *", "0 0 0 * * *", "0  6 * * *", " 0 6 * * *", "0 6 * * *;rm",
                "@daily", ""}) {
            assertEquals(Set.of("cron"), violatedFields(withCron(cron)), "cron '" + cron + "'");
        }
    }

    @Test
    void requiredFieldsAndJobTypeAreChecked() {
        assertEquals(Set.of("id", "name", "cron", "jobType"),
                violatedFields(new ScheduleDTO(0L, " ", null, "SCRIPT", null, null, null, null)));
        assertEquals(Set.of("name"), violatedFields(ScheduleDTO.request("n".repeat(151), "* * * * *",
                JobTypes.TEST_ECHO, null)));
    }
}
