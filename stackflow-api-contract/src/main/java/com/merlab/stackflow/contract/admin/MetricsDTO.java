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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * Response of {@code GET /admin/metrics} (ADMIN): a snapshot of the server's metrics as named numbers.
 *
 * <p>Names are dotted and lower case. The ones listed in {@link #STANDARD} are always present; more may be added
 * (how they are collected is the spike K1.1). The same names are what an alert rule without a stream watches
 * ({@code AlertRuleDTO.metric}). Prometheus reads the same numbers from WildFly's {@code /metrics}.</p>
 *
 * <p>Example: {@code {"takenAt":"2026-12-05T12:00:00Z","values":{"jvm.heap.used.bytes":5.2E8,
 * "jvm.heap.max.bytes":2.0E9,"jvm.threads":84.0,"jvm.uptime.seconds":3600.0,"jobs.pending":2.0,"jobs.running":1.0,
 * "jobs.failed.total":0.0,"streams.running":1.0,"stack.sessions":3.0}}}</p>
 *
 * @param takenAt when the snapshot was taken (ISO-8601)
 * @param values  metric name to value
 */
public record MetricsDTO(
        @NotBlank String takenAt,
        @NotNull Map<@NotBlank String, @NotNull Double> values) {

    public static final String JVM_HEAP_USED = "jvm.heap.used.bytes";
    public static final String JVM_HEAP_MAX = "jvm.heap.max.bytes";
    public static final String JVM_THREADS = "jvm.threads";
    public static final String JVM_UPTIME = "jvm.uptime.seconds";
    public static final String JOBS_PENDING = "jobs.pending";
    public static final String JOBS_RUNNING = "jobs.running";
    public static final String JOBS_FAILED_TOTAL = "jobs.failed.total";
    public static final String STREAMS_RUNNING = "streams.running";
    public static final String STACK_SESSIONS = "stack.sessions";

    /** Metrics every snapshot has. */
    public static final List<String> STANDARD = List.of(JVM_HEAP_USED, JVM_HEAP_MAX, JVM_THREADS, JVM_UPTIME,
            JOBS_PENDING, JOBS_RUNNING, JOBS_FAILED_TOTAL, STREAMS_RUNNING, STACK_SESSIONS);

    /** The value of a metric, or {@code null} if it is not in the snapshot. */
    public Double value(String name) {
        return values == null || name == null ? null : values.get(name);
    }

    /** Whether all {@link #STANDARD} metrics are present. */
    public boolean complete() {
        return values != null && values.keySet().containsAll(STANDARD);
    }
}
