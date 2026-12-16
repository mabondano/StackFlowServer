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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.common.ApiPaths;
import org.junit.jupiter.api.Test;

/**
 * {@code /modelforge} (H3.4) of the running server. With {@code -Dstackflow.it.modelforge=true} a Mac mini, real or
 * simulated, must answer; without it, both answers of the server must fit together.
 */
class ModelForgeIT extends AbstractExampleIT {

    private static final String MODELFORGE = ApiPaths.API_BASE + ApiPaths.ModelForge.RESOURCE;

    @Test
    void theStatusAndTheListFitTogether() throws Exception {
        JsonNode status = read(200, get(MODELFORGE + ApiPaths.ModelForge.STATUS));
        boolean reachable = status.get("reachable").asBoolean();
        if (Boolean.getBoolean("stackflow.it.modelforge")) {
            assertTrue(reachable, status.toString());
        }
        if (reachable) {
            JsonNode models = read(200, get(MODELFORGE + ApiPaths.ModelForge.MODELS));
            assertTrue(models.isArray());
            models.forEach(model -> assertFalse(model.get("name").asText().isBlank()));
        } else {
            String code = read(503, get(MODELFORGE + ApiPaths.ModelForge.MODELS)).get("code").asText();
            assertEquals(status.get("installed").asBoolean() ? "ENGINE_UNAVAILABLE" : "ENGINE_NOT_INSTALLED", code);
        }
    }
}
