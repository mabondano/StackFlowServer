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
package com.merlab.stackflow.contract.admin;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.common.ComponentHealthDTO;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link ComponentDTO} and {@link MetricsDTO}. */
class ComponentMetricsDTOTest {

    private static Map<String, Double> standardValues() {
        Map<String, Double> values = new LinkedHashMap<>();
        values.put(MetricsDTO.JVM_HEAP_USED, 5.2e8);
        values.put(MetricsDTO.JVM_HEAP_MAX, 2.0e9);
        values.put(MetricsDTO.JVM_THREADS, 84.0);
        values.put(MetricsDTO.JVM_UPTIME, 3600.0);
        values.put(MetricsDTO.JOBS_PENDING, 2.0);
        values.put(MetricsDTO.JOBS_RUNNING, 1.0);
        values.put(MetricsDTO.JOBS_FAILED_TOTAL, 0.0);
        values.put(MetricsDTO.STREAMS_RUNNING, 1.0);
        values.put(MetricsDTO.STACK_SESSIONS, 3.0);
        return values;
    }

    @Test
    void componentReadsTheDocumentedJson() {
        ComponentDTO pegasus = new ComponentDTO("pegasus", "ENGINE", "UP", "0.9.0", null, Map.of("memoryBackend", "redis"),
                "2026-12-05T12:00:00Z");
        String json = "{\"name\":\"pegasus\",\"kind\":\"ENGINE\",\"status\":\"UP\",\"version\":\"0.9.0\","
                + "\"properties\":{\"memoryBackend\":\"redis\"},\"checkedAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(pegasus, fromJson(json, ComponentDTO.class));
        assertEquals(json, toJson(pegasus));
        assertValid(pegasus);
        assertEquals(new ComponentHealthDTO("pegasus", "UP", null), pegasus.toHealth());
    }

    @Test
    void notInstalledAndDownComponents() {
        ComponentDTO forge = new ComponentDTO("modelforge", "ENGINE", "NOT_INSTALLED", null,
                "built without the modelforge profile", null, "2026-12-05T12:00:00Z");
        assertEquals(forge, roundTrip(forge, ComponentDTO.class));
        assertValid(forge);
        assertEquals("NOT_INSTALLED", forge.toHealth().status());
        ComponentDTO jms = new ComponentDTO("jms", "MESSAGING", "DOWN", null, "queue not deployed", null, "t");
        assertValid(jms);
        assertValid(jms.toHealth());
        assertEquals(Set.of("name", "kind", "status", "version", "detail", "checkedAt"), violatedFields(
                new ComponentDTO("", "CACHE", "UNKNOWN", "v".repeat(51), "d".repeat(501), null, " ")));
    }

    @Test
    void metricsReadTheDocumentedJson() {
        MetricsDTO metrics = new MetricsDTO("2026-12-05T12:00:00Z", standardValues());
        String json = "{\"takenAt\":\"2026-12-05T12:00:00Z\",\"values\":{\"jvm.heap.used.bytes\":5.2E8,"
                + "\"jvm.heap.max.bytes\":2.0E9,\"jvm.threads\":84.0,\"jvm.uptime.seconds\":3600.0,\"jobs.pending\":2.0,"
                + "\"jobs.running\":1.0,\"jobs.failed.total\":0.0,\"streams.running\":1.0,\"stack.sessions\":3.0}}";
        assertEquals(metrics, fromJson(json, MetricsDTO.class));
        assertEquals(json, toJson(metrics));
        assertValid(metrics);
        assertTrue(metrics.complete());
        assertEquals(2.0, metrics.value(MetricsDTO.JOBS_PENDING));
        assertNull(metrics.value("unknown.metric"));
        assertNull(metrics.value(null));
    }

    @Test
    void extraMetricsAndMissingOnes() {
        Map<String, Double> values = standardValues();
        values.put("batch.chunks.done", 128.0);
        MetricsDTO more = new MetricsDTO("t", values);
        assertEquals(more, roundTrip(more, MetricsDTO.class));
        assertTrue(more.complete());
        MetricsDTO partial = new MetricsDTO("t", Map.of(MetricsDTO.JVM_THREADS, 84.0));
        assertValid(partial);
        assertFalse(partial.complete());
        assertFalse(new MetricsDTO("t", null).complete());
    }

    @Test
    void metricsAreChecked() {
        Map<String, Double> bad = new HashMap<>();
        bad.put(" ", 1.0);
        bad.put("jobs.pending", null);
        assertEquals(Set.of("takenAt", "values<K>[ ].<map key>", "values[jobs.pending].<map value>"),
                violatedFields(new MetricsDTO("", bad)));
        assertEquals(Set.of("values"), violatedFields(new MetricsDTO("t", null)));
    }
}
