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
import com.merlab.stackflow.domain.ml.ForgeModel;
import com.merlab.stackflow.domain.ml.ForgeStatus;
import java.util.List;

/**
 * The only door to ModelForge, which runs on a Mac mini and not in this server (DISENO_REVISION_3 §8, step H3.1).
 *
 * <p>For now ModelForge only informs (DA-023, {@code design/MODELFORGE_API.md}). Training over HTTP comes with H4.</p>
 */
public interface ModelForgePort {

    /** Name of this engine in {@code /health/ready} and {@code /info}. */
    String ENGINE = "modelforge";

    /** Asks ModelForge now. Never throws: the answer says why it cannot be used. */
    ForgeStatus status();

    /**
     * The cards of all models, in the order of ModelForge.
     *
     * @throws com.merlab.stackflow.domain.error.EngineNotInstalledException (503) if this server has no ModelForge
     * @throws com.merlab.stackflow.domain.error.EngineUnavailableException  (503) if it cannot be reached, does not
     *         accept the key or sends something else
     * @throws com.merlab.stackflow.domain.error.UpstreamTimeoutException    (504) if it takes too long
     */
    List<ForgeModel> models();

    /** State of the engine. Never throws: an engine that does not answer is {@code DOWN}. */
    EngineHealth health();
}
