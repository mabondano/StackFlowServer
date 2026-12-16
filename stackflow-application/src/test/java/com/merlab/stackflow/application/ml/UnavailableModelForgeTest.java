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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.ports.ModelForgePort;
import org.junit.jupiter.api.Test;

class UnavailableModelForgeTest {

    private final ModelForgePort modelForge = new UnavailableModelForge();

    @Test
    void saysThatModelForgeIsNotInstalled() {
        assertFalse(modelForge.status().installed());
        assertFalse(modelForge.status().reachable());
        assertEquals(EngineHealth.of("modelforge", HealthState.NOT_INSTALLED), modelForge.health());
        assertEquals("modelforge", assertThrows(EngineNotInstalledException.class, modelForge::models).engine());
    }
}
