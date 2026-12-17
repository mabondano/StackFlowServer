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
import com.merlab.stackflow.contract.admin.ComponentDTO;
import com.merlab.stackflow.contract.admin.MetricsDTO;
import com.merlab.stackflow.contract.common.ApiPaths;
import java.net.http.HttpResponse;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Black-box test of {@code /admin/metrics} (K1.3) and {@code /admin/components} (K2.1). */
class MonitorIT extends AbstractStackflowIT {

    private static final String ADMIN = ApiPaths.API_BASE + ApiPaths.Admin.RESOURCE;
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void theStandardMetricsAreThere() throws Exception {
        HttpResponse<String> response = get(ADMIN + ApiPaths.Admin.METRICS);
        assertEquals(200, response.statusCode(), response.body());
        MetricsDTO metrics = JSON.readValue(response.body(), MetricsDTO.class);
        assertTrue(metrics.values().keySet().containsAll(MetricsDTO.STANDARD), response.body());
    }

    @Test
    void prometheusGetsText() throws Exception {
        HttpResponse<String> response = get("/q/metrics");
        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.body().contains("stackflow_jobs_running"), response.body());
        assertEquals(401, getAnonymous("/q/metrics").statusCode());
    }

    @Test
    void theDatabaseAndMerLabCoreWork() throws Exception {
        HttpResponse<String> response = get(ADMIN + ApiPaths.Admin.COMPONENTS);
        assertEquals(200, response.statusCode(), response.body());
        assertEquals(2, Arrays.stream(JSON.readValue(response.body(), ComponentDTO[].class))
                .filter(part -> part.name().equals("database") || part.name().equals("merlabcore"))
                .filter(part -> part.status().equals("UP")).count(), response.body());
    }
}
