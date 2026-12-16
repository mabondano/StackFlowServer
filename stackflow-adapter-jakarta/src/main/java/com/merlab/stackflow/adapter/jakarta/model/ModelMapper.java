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

import com.merlab.stackflow.adapter.jakarta.stack.StackMapper;
import com.merlab.stackflow.application.ml.LocalModelService.Order;
import com.merlab.stackflow.application.ml.LocalModelService.Prediction;
import com.merlab.stackflow.application.ml.ModelService.Content;
import com.merlab.stackflow.contract.model.ModelDTO;
import com.merlab.stackflow.contract.model.ModelFileDTO;
import com.merlab.stackflow.contract.model.PredictResultDTO;
import com.merlab.stackflow.contract.model.TrainRequestDTO;
import com.merlab.stackflow.storage.data.DataManagerServiceBean;
import com.merlab.stackflow.storage.entity.ModelFiles;
import com.merlab.stackflow.storage.entity.Models;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** Models between JSON and the database (H1.2). */
final class ModelMapper {

    private ModelMapper() {
    }

    static Content content(ModelDTO body) {
        return new Content(body.name(), body.description(), body.origin(), body.algorithm());
    }

    static Order order(TrainRequestDTO body) {
        return new Order(body.datasetRef(), body.algorithm(), body.params());
    }

    static PredictResultDTO toDTO(Prediction prediction) {
        return new PredictResultDTO(prediction.modelId(), prediction.version(), StackMapper.toDTOs(prediction.outputs()),
                prediction.latencyMs());
    }

    static ModelDTO toDTO(Models model) {
        return new ModelDTO(model.getId(), model.getName(), model.getDescription(), model.getOrigin(), model.getAlgorithm(),
                model.getStatus(), model.getVersion(), metrics(model.getMetricsJson()), text(model.getCreatedAt()));
    }

    static ModelFileDTO toDTO(ModelFiles link) {
        return new ModelFileDTO(link.getId(), link.getModelId(), link.getVersion(), link.getFormat(),
                String.valueOf(link.getFile().getId()), link.getFile().getSizeBytes(), text(link.getCreatedAt()));
    }

    private static Map<String, Double> metrics(String json) {
        if (json == null) {
            return null;
        }
        Map<String, Double> metrics = new LinkedHashMap<>();
        DataManagerServiceBean.object(json).forEach((name, value) -> metrics.put(name, ((Number) value).doubleValue()));
        return metrics;
    }

    private static String text(Instant time) {
        return time == null ? null : time.toString();
    }
}
