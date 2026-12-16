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
package com.merlab.stackflow.application.ml;

import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.ml.ForgeModel;
import com.merlab.stackflow.domain.ml.ForgeStatus;
import com.merlab.stackflow.ports.ModelForgePort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

/**
 * ModelForge when the server was built without its adapter: the normal case (H3.1). The adapter of the
 * {@code modelforge} profile replaces this bean as an enabled CDI alternative.
 *
 * <p>Not installed is no failure: the server stays {@code UP}, and what needs ModelForge answers 503
 * {@code ENGINE_NOT_INSTALLED}.</p>
 */
@ApplicationScoped
public class UnavailableModelForge implements ModelForgePort {

    @Override
    public ForgeStatus status() {
        return ForgeStatus.notInstalled("This server was built without the profile modelforge");
    }

    @Override
    public List<ForgeModel> models() {
        throw new EngineNotInstalledException(ENGINE);
    }

    @Override
    public EngineHealth health() {
        return EngineHealth.of(ENGINE, HealthState.NOT_INSTALLED);
    }
}
