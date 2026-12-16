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
package com.merlab.stackflow.adapter.jakarta.model;

import com.merlab.stackflow.contract.model.ModelForgeModelDTO;
import com.merlab.stackflow.contract.model.ModelForgeStatusDTO;
import com.merlab.stackflow.domain.ml.ForgeModel;
import com.merlab.stackflow.domain.ml.ForgeStatus;
import java.time.temporal.ChronoUnit;

/** What ModelForge says, as JSON (H3.4). */
final class ModelForgeMapper {

    private ModelForgeMapper() {
    }

    /** {@code queue} stays empty until ModelForge trains over HTTP (H4). */
    static ModelForgeStatusDTO toDTO(ForgeStatus status) {
        return new ModelForgeStatusDTO(status.installed(), status.reachable(), status.version(), null, status.message(),
                status.checkedAt().truncatedTo(ChronoUnit.SECONDS).toString());
    }

    static ModelForgeModelDTO toDTO(ForgeModel model) {
        return new ModelForgeModelDTO(model.name(), model.version(), model.task(), model.status(), model.baseModel(),
                model.method(), model.format(), model.sizeBytes(), model.trainedAt(), model.dataset(), model.metrics(),
                model.usedBy(), model.notes());
    }
}
