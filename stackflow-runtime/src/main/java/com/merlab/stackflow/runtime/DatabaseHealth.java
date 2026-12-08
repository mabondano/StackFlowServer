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
import java.util.Optional;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;

/**
 * Health of the database, taken from the DataSource health check of Quarkus (DISENO_REVISION_3 §11.1: replaces
 * {@code DatabaseHealthBean}). That check is a readiness check named {@value #DATASOURCE_CHECK}; it is on while
 * {@code quarkus.datasource.health.enabled=true}.
 */
public final class DatabaseHealth {

    /** Name of the readiness check of the Quarkus DataSource (quarkus-agroal). */
    public static final String DATASOURCE_CHECK = "Database connections health check";

    private DatabaseHealth() {
    }

    /**
     * The {@code database} component from the readiness checks: {@code UP} or {@code DOWN}, as the DataSource check
     * answers (it catches connection errors itself and answers {@code DOWN}); empty if there is no such check.
     * Another check that throws is skipped: its name cannot be known.
     */
    public static Optional<EngineHealth> from(Iterable<HealthCheck> readinessChecks) {
        for (HealthCheck check : readinessChecks) {
            HealthCheckResponse response;
            try {
                response = check.call();
            } catch (RuntimeException e) {
                continue;
            }
            if (DATASOURCE_CHECK.equals(response.getName())) {
                HealthState state = response.getStatus() == HealthCheckResponse.Status.UP
                        ? HealthState.UP : HealthState.DOWN;
                return Optional.of(EngineHealth.of(HealthAggregator.DATABASE, state));
            }
        }
        return Optional.empty();
    }
}
