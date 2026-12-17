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

import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.ml.ForgeStatus;
import com.merlab.stackflow.domain.monitor.Component;
import com.merlab.stackflow.domain.monitor.Component.Kind;
import com.merlab.stackflow.domain.monitor.ComponentSource;
import com.merlab.stackflow.domain.monitor.MetricSource;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.ModelForgePort;
import com.merlab.stackflow.ports.PegasusRagPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.Readiness;

/**
 * CDI bean of {@link MonitorService} (DA-006). Thin (R2): it only collects the health of each
 * component and lets {@link HealthAggregator} decide.
 *
 * <p>Components: the database (C1.6), from the DataSource health check of Quarkus ({@link DatabaseHealth}),
 * MerLabCore (E1.5), and the optional PegasusRAG (J1.2) and ModelForge (H3.1).</p>
 */
@ApplicationScoped
public class MonitorServiceBean implements MonitorService {

    private static final Logger LOG = Logger.getLogger(MonitorServiceBean.class.getName());

    private final Iterable<HealthCheck> readinessChecks;
    private final MerLabCorePort merLabCore;
    private final PegasusRagPort pegasus;
    private final ModelForgePort modelForge;
    private final Iterable<MetricSource> metrics;
    private final Iterable<ComponentSource> components;

    @Inject
    public MonitorServiceBean(@Readiness Instance<HealthCheck> readinessChecks, MerLabCorePort merLabCore,
            PegasusRagPort pegasus, ModelForgePort modelForge, @Any Instance<MetricSource> metrics,
            @Any Instance<ComponentSource> components) {
        this.metrics = metrics;
        this.components = components;
        this.readinessChecks = readinessChecks;
        this.merLabCore = merLabCore;
        this.pegasus = pegasus;
        this.modelForge = modelForge;
    }

    /** For unit tests: plain lists. */
    MonitorServiceBean(List<HealthCheck> readinessChecks, MerLabCorePort merLabCore, PegasusRagPort pegasus,
            ModelForgePort modelForge, List<MetricSource> metrics, List<ComponentSource> components) {
        this.metrics = metrics;
        this.components = components;
        this.readinessChecks = readinessChecks;
        this.merLabCore = merLabCore;
        this.pegasus = pegasus;
        this.modelForge = modelForge;
    }

    @Override
    public EngineHealth health() {
        return HealthAggregator.aggregate(componentHealth());
    }

    /** Health of each component, in a stable order (database first). */
    List<EngineHealth> componentHealth() {
        List<EngineHealth> parts = new ArrayList<>();
        DatabaseHealth.from(readinessChecks).ifPresent(parts::add);
        parts.add(merLabCore.health());
        parts.add(pegasus.health());
        parts.add(modelForge.health());
        return parts;
    }

    @Override
    public Map<String, Double> metrics() {
        Map<String, Double> all = new TreeMap<>();
        for (MetricSource source : metrics) {
            try {
                all.putAll(source.metrics());
            } catch (RuntimeException e) {
                // the others are still true, for example while the database is off
                LOG.log(Level.WARNING, "Some metrics cannot be read now", e);
            }
        }
        return all;
    }

    @Override
    public List<Component> components() {
        List<Component> all = new ArrayList<>();
        components.forEach(source -> all.add(source.component()));
        all.add(engine(merLabCore.health(), LibraryVersion.of("com.merlab", "merlab-core"), "It cannot calculate"));
        EngineHealth rag = pegasus.health();
        all.add(engine(rag, rag.state() == HealthState.NOT_INSTALLED ? null
                : LibraryVersion.of("com.merlab.rag", "merlab-rag-distribution"), switch (rag.state()) {
                    case NOT_INSTALLED -> "It is not in this build, or stackflow.pegasus.host is empty";
                    case DEGRADED -> "It runs, but its models on the Mac mini do not answer";
                    default -> "It cannot start; the server log says why";
                }));
        ForgeStatus forge = modelForge.status();
        all.add(new Component(ModelForgePort.ENGINE, Kind.ENGINE, forge.reachable() ? HealthState.UP
                : forge.installed() ? HealthState.DOWN : HealthState.NOT_INSTALLED, forge.version(), forge.message(), null));
        all.add(new Component("messaging", Kind.MESSAGING, HealthState.NOT_INSTALLED, null,
                "There is no message broker; the server does not need one", null));
        all.sort(Comparator.comparing(Component::kind)); // stable: equal kinds stay in this order
        return all;
    }

    private static Component engine(EngineHealth health, String version, String problem) {
        return new Component(health.engine(), Kind.ENGINE, health.state(), version,
                health.state() == HealthState.UP ? null : problem, null);
    }
}
