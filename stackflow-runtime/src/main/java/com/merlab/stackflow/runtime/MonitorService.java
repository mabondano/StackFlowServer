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
import com.merlab.stackflow.domain.monitor.Component;
import com.merlab.stackflow.ports.ServerMetrics;
import java.util.List;

/** Monitoring of the running server (DISENO_REVISION_3 §11: replaces {@code HealthService}). */
public interface MonitorService extends ServerMetrics {

    /**
     * Health of the whole server: engine {@code stackflow}, the overall state and the state of each
     * component (database, engines). See {@link HealthAggregator} for the rules.
     */
    EngineHealth health();

    /** Every part of the installation, checked now (K2.1): database, engines, storage and messaging. */
    List<Component> components();
}
