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
package com.merlab.stackflow.adapter.jakarta.scenario;

import com.merlab.stackflow.adapter.jakarta.pipeline.PipelineMapper;
import com.merlab.stackflow.adapter.jakarta.stack.StackMapper;
import com.merlab.stackflow.contract.pipeline.PipelineRunRequestDTO;
import com.merlab.stackflow.contract.scenario.ScenarioDTO;
import com.merlab.stackflow.contract.scenario.ScenarioEntityDTO;
import com.merlab.stackflow.pipeline.PipelineRunRequest;
import com.merlab.stackflow.scenario.SavedScenario;
import com.merlab.stackflow.scenario.ScenarioContent;
import java.util.List;

/** {@code /scenarios} (GSM5.4): {@link ScenarioDTO} ↔ the scenario module. Pure Java (R8). */
public final class ScenarioMapper {

    private ScenarioMapper() {
    }

    /**
     * Data, configuration and stack go the same way as in the run of a pipeline, so the same errors come back.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if a value does not fit its type
     */
    public static ScenarioContent toContent(ScenarioDTO body) {
        PipelineRunRequest checked = PipelineMapper.toRequest(1,
                new PipelineRunRequestDTO(null, body.data(), body.config(), body.stackSnapshot(), null));
        return new ScenarioContent(body.name(), body.description(), body.projectId(), body.pipelineVersion(),
                body.data() == null ? List.of() : body.data().stream().map(ScenarioMapper::toData).toList(),
                checked.config(), checked.stackSnapshot());
    }

    public static ScenarioContent.Data toData(ScenarioEntityDTO body) {
        return new ScenarioContent.Data(body.ref(), body.role());
    }

    public static ScenarioDTO toDTO(SavedScenario saved) {
        return new ScenarioDTO(saved.id(), saved.name(), saved.description(), saved.projectId(), saved.pipelineVersion(),
                saved.data().stream().map(ScenarioMapper::toDTO).toList(), saved.config(),
                saved.stackSnapshot().isEmpty() ? null : StackMapper.toDTOs(saved.stackSnapshot()),
                saved.ready() ? "READY" : "DRAFT", saved.missing(), saved.goldenRunId() != null, saved.goldenRunId(),
                saved.createdBy(), saved.createdAt().toString(), saved.updatedAt().toString());
    }

    public static ScenarioEntityDTO toDTO(SavedScenario.Data data) {
        return new ScenarioEntityDTO(data.id(), data.ref(), data.role(), data.available());
    }
}
