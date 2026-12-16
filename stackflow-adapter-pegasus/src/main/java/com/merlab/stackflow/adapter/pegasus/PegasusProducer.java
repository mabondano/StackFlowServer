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
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import java.nio.file.Path;

/** Offers the {@link PegasusRagAdapter} as a CDI bean (R3), in the place of {@code UnavailablePegasusRag}. */
@ApplicationScoped
public class PegasusProducer {

    @Produces
    @Alternative
    @Priority(1)
    @ApplicationScoped
    PegasusRagPort pegasus(ConfigProvider config) {
        return new PegasusRagAdapter(() -> config.find(ConfigKeys.PEGASUS_HOST).filter(host -> !host.isBlank()),
                () -> Path.of(config.find(ConfigKeys.PEGASUS_DIR).orElseThrow()));
    }

    void stop(@Disposes PegasusRagPort pegasus) throws Exception {
        if (pegasus instanceof AutoCloseable running) {
            running.close();
        }
    }
}
