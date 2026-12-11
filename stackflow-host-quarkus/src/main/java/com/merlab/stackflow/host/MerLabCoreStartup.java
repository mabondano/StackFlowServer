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

import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.registry.OperationRegistry;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * At start, checks that MerLabCore works, loads the list of its operations (E3.1) and says so in the
 * log (E1.5). If it does not, the server still starts, so that
 * {@code /health/ready} can tell what is wrong.
 */
@ApplicationScoped
public class MerLabCoreStartup {

    private static final Logger LOG = Logger.getLogger(MerLabCoreStartup.class.getName());

    void onStart(@Observes StartupEvent event, MerLabCorePort merLabCore, OperationRegistry registry) {
        if (merLabCore.health().state() == HealthState.UP) {
            LOG.log(Level.INFO, "MerLabCore works: {0} RPN operations, {1} algorithms", new Object[] {
                registry.count(OperationSource.MERLABCORE_RPN), registry.count(OperationSource.MERLABCORE_ALGORITHM)});
        } else {
            LOG.severe("MerLabCore does not work; see the warning above");
        }
    }
}
