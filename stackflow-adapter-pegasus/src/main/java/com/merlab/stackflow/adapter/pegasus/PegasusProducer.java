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
package com.merlab.stackflow.adapter.pegasus;

import com.merlab.stackflow.domain.config.ConfigKeys;
import com.merlab.stackflow.domain.config.ConfigProvider;
import com.merlab.stackflow.ports.PegasusRagPort;
import com.merlab.stackflow.ports.UseCaseFactoryPort;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import java.nio.file.Path;

/**
 * Offers the {@link PegasusRagAdapter} and its UseCase Factory as CDI beans (R3), in the place of
 * {@code UnavailablePegasusRag} and {@code UnavailableUseCaseFactory}. Both use the same engine.
 */
@ApplicationScoped
public class PegasusProducer {

    private final PegasusRagAdapter adapter;

    /** Only for the CDI proxy. */
    protected PegasusProducer() {
        this.adapter = null;
    }

    @Inject
    public PegasusProducer(ConfigProvider config) {
        this.adapter = new PegasusRagAdapter(() -> config.find(ConfigKeys.PEGASUS_HOST).filter(host -> !host.isBlank()),
                () -> Path.of(config.find(ConfigKeys.PEGASUS_DIR).orElseThrow()));
    }

    @Produces
    @Alternative
    @Priority(1)
    @ApplicationScoped
    PegasusRagPort pegasus() {
        return adapter;
    }

    @Produces
    @Alternative
    @Priority(1)
    @ApplicationScoped
    UseCaseFactoryPort factory() {
        return adapter.factory();
    }

    @PreDestroy
    void stop() {
        adapter.close();
    }
}
