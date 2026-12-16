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
package com.merlab.stackflow.adapter.modelforge;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.ports.ModelForgePort;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.enterprise.inject.Produces;
import java.time.Duration;

/** Offers the {@link ModelForgeRemoteAdapter} as a CDI bean (R3), in the place of {@code UnavailableModelForge}. */
@ApplicationScoped
public class ModelForgeProducer {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    @Produces
    @Alternative
    @Priority(1)
    @ApplicationScoped
    ModelForgePort modelForge(ConfigProvider config) {
        return new ModelForgeRemoteAdapter(() -> config.find(ConfigKeys.MODELFORGE_URL),
                () -> config.find(ConfigKeys.MODELFORGE_API_KEY), TIMEOUT);
    }
}
