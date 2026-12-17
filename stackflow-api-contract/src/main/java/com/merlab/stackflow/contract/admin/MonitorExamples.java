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

/** Examples for Swagger UI of {@code /admin/metrics} and {@code /admin/components} (K1.3, K2.1). */
public final class MonitorExamples {

    /** Answer of {@code GET /admin/metrics}. */
    public static final String METRICS = """
            {"takenAt":"2026-12-17T12:00:00Z","values":{"batch.running":0.0,"data.loading.bytes":0.0,
             "jobs.failed.total":2.0,"jobs.pending":0.0,"jobs.running":1.0,"jobs.serial.waiting":0.0,
             "jvm.heap.max.bytes":8.5E9,"jvm.heap.used.bytes":4.2E8,"jvm.heap.used.percent":4.9,"jvm.threads":64.0,
             "jvm.uptime.seconds":3600.0,"stack.sessions":3.0,"streams.running":1.0}}""";

    /** Answer of {@code GET /admin/components}. */
    public static final String COMPONENTS = """
            [{"name":"database","kind":"DATABASE","status":"UP","version":"11.4.2-MariaDB",
              "properties":{"product":"MariaDB","schema":"stackflowdb"},"checkedAt":"2026-12-17T12:00:00Z"},
             {"name":"merlabcore","kind":"ENGINE","status":"UP","properties":{},"checkedAt":"2026-12-17T12:00:00Z"},
             {"name":"modelforge","kind":"ENGINE","status":"NOT_INSTALLED","detail":"This server has no ModelForge",
              "properties":{},"checkedAt":"2026-12-17T12:00:00Z"}]""";

    private MonitorExamples() {
    }
}
