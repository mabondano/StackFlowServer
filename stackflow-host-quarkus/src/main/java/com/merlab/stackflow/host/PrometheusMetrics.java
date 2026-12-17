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

import com.merlab.stackflow.contract.admin.MetricsDTO;
import com.merlab.stackflow.runtime.MonitorService;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Gives the numbers of {@code GET /admin/metrics} to Prometheus, too (K1.1): {@code jobs.running} is
 * {@code stackflow_jobs_running} at {@code /stackflow/q/metrics}. Quarkus adds its own for the JVM and the requests.
 */
@ApplicationScoped
public class PrometheusMetrics {

    /** One visit of Prometheus asks for each number; they all come from the same moment. */
    private static final long AGE_NANOS = 1_000_000_000L;

    private final MonitorService monitor;
    private final MeterRegistry registry;
    private Map<String, Double> last = Map.of();
    private long takenAt;

    @Inject
    public PrometheusMetrics(MonitorService monitor, MeterRegistry registry) {
        this.monitor = monitor;
        this.registry = registry;
    }

    void onStart(@Observes StartupEvent event) {
        Set<String> names = new TreeSet<>(MetricsDTO.STANDARD); // these also if the database is still off
        names.addAll(monitor.metrics().keySet());
        for (String name : names) {
            Gauge.builder("stackflow." + name, () -> value(name)).strongReference(true).register(registry);
        }
    }

    private synchronized Double value(String name) {
        if (last.isEmpty() || System.nanoTime() - takenAt > AGE_NANOS) {
            last = monitor.metrics();
            takenAt = System.nanoTime();
        }
        return last.get(name); // null: not a number, for example while the database is off
    }
}
