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
package com.merlab.stackflow.runtime;

import com.merlab.stackflow.domain.monitor.MetricSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.lang.management.ManagementFactory;
import java.util.Map;

/** Memory, threads and age of the process (K1.2). */
@ApplicationScoped
public class JvmMetricsBean implements MetricSource {

    private final ResourceManagerBean resources;

    @Inject
    public JvmMetricsBean(ResourceManagerBean resources) {
        this.resources = resources;
    }

    @Override
    public Map<String, Double> metrics() {
        Runtime jvm = Runtime.getRuntime();
        double used = jvm.totalMemory() - jvm.freeMemory();
        double max = jvm.maxMemory();
        return Map.of("jvm.heap.used.bytes", used, "jvm.heap.max.bytes", max, "jvm.heap.used.percent", 100 * used / max,
                "jvm.threads", (double) ManagementFactory.getThreadMXBean().getThreadCount(),
                "jvm.uptime.seconds", ManagementFactory.getRuntimeMXBean().getUptime() / 1000.0,
                "data.loading.bytes", (double) resources.inUse());
    }
}
