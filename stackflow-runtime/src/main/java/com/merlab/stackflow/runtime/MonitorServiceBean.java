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
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;
import java.util.List;

/**
 * CDI bean of {@link MonitorService} (DA-006). Thin (R2): it only collects the health of each
 * component and lets {@link HealthAggregator} decide.
 *
 * <p>Components are added in the steps that create them: the database in C1.6, MerLabCore in E1.5,
 * the optional engines with their adapters. Until then the server reports {@code UP} without
 * components.</p>
 */
@ApplicationScoped
public class MonitorServiceBean implements MonitorService {

    @Override
    public EngineHealth health() {
        return HealthAggregator.aggregate(componentHealth());
    }

    /** Health of each component, in a stable order (database first). */
    List<EngineHealth> componentHealth() {
        return new ArrayList<>();
    }
}
