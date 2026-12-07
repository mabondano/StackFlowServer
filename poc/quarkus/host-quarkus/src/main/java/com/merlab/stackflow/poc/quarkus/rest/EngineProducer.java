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
package com.merlab.stackflow.poc.quarkus.rest;

import com.merlab.stackflow.poc.quarkus.adapter.MerLabCoreSignalTransformAdapter;
import com.merlab.stackflow.poc.quarkus.port.SignalTransformPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/** Wires the pure-Java adapters as CDI beans (in WildFly this is what the EJBs do with {@code new}). */
@ApplicationScoped
public class EngineProducer {

    @Produces
    @ApplicationScoped
    SignalTransformPort signalTransforms() {
        return new MerLabCoreSignalTransformAdapter();
    }
}
