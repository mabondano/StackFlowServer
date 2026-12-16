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
package com.merlab.stackflow.ports;

import com.merlab.stackflow.domain.health.EngineHealth;

/**
 * The only door to ModelForge, which runs on a Mac mini and not in this server (DISENO_REVISION_3 §8, step H3.1).
 *
 * <p>ModelForge does not exist yet. What the server asks it is decided with the user in H3.2
 * ({@code design/MODELFORGE_API.md}); those methods are added then.</p>
 */
public interface ModelForgePort {

    /** Name of this engine in {@code /health/ready} and {@code /info}. */
    String ENGINE = "modelforge";

    /** Whether this server has the adapter that talks to ModelForge. */
    boolean isInstalled();

    /** State of the engine. Never throws: an engine that does not answer is {@code DOWN}. */
    EngineHealth health();
}
