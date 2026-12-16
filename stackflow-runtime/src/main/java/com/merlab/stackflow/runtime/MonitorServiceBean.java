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
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.ModelForgePort;
import com.merlab.stackflow.ports.PegasusRagPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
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

    private final Iterable<HealthCheck> readinessChecks;
    private final MerLabCorePort merLabCore;
    private final PegasusRagPort pegasus;
    private final ModelForgePort modelForge;

    @Inject
    public MonitorServiceBean(@Readiness Instance<HealthCheck> readinessChecks, MerLabCorePort merLabCore,
            PegasusRagPort pegasus, ModelForgePort modelForge) {
        this.readinessChecks = readinessChecks;
        this.merLabCore = merLabCore;
        this.pegasus = pegasus;
        this.modelForge = modelForge;
    }

    /** For unit tests: the readiness checks as a plain list. */
    MonitorServiceBean(List<HealthCheck> readinessChecks, MerLabCorePort merLabCore, PegasusRagPort pegasus,
            ModelForgePort modelForge) {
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
}
