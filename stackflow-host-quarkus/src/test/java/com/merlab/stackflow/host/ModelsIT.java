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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.model.ModelExamples;
import org.junit.jupiter.api.Test;

/** {@code /models} over HTTP (H1.2, H2.3): a model gets a file and gives it back; it learns and predicts. */
class ModelsIT extends AbstractExampleIT {

    private static final String MODELS = ApiPaths.API_BASE + ApiPaths.Models.RESOURCE;
    private static final String DATASETS = ApiPaths.API_BASE + ApiPaths.Datasets.RESOURCE;

    @Test
    void aModelHasAFile() throws Exception {
        long file = upload("eurusd-h1.csv", "text/csv");
        long model = 0;
        try {
            model = read(201, sendJson("POST", MODELS, ModelExamples.CREATE)).get("id").asLong();
            assertEquals("Kinds of flowers",
                    read(200, sendJson("PUT", MODELS + "/" + model, ModelExamples.UPDATE)).get("name").asText());
            read(200, get(MODELS + "/" + model));
            assertTrue(get(MODELS).body().contains("Kinds of flowers"));
            String files = MODELS + "/" + model + "/files";
            read(201, sendJson("POST", files, "{\"fileId\":\"" + file + "\",\"format\":\"csv\"}"));
            assertEquals(file, read(200, get(files)).get(0).get("fileId").asLong());
            assertTrue(get(files + "/" + file).body().startsWith("time,open,high,low,close,volume"));
        } finally {
            delete(MODELS, model);
            delete(FILES, file);
        }
    }

    @Test
    void aModelLearnsAndPredicts() throws Exception {
        long file = upload("flowers.json", "application/json");
        long dataset = 0;
        long model = 0;
        long recipe = 0;
        try {
            dataset = read(201, sendJson("POST", DATASETS + "/import", "{\"fileId\":\"" + file
                    + "\",\"format\":\"JSON\",\"options\":{\"name\":\"flowers\"}}")).get("id").asLong();
            model = read(201, sendJson("POST", MODELS, ModelExamples.CREATE)).get("id").asLong();
            JsonNode trained = result(read(202, sendJson("POST", MODELS + "/" + model + "/train",
                    ModelExamples.TRAIN.replace("dataset:3", "dataset:" + dataset))).get("jobId").asText());
            recipe = trained.get("fileId").asLong();
            assertEquals(1, trained.get("modelVersion").asInt());
            JsonNode outputs = read(200, sendJson("POST", MODELS + "/" + model + "/predict", ModelExamples.PREDICT))
                    .get("outputs");
            assertEquals(0, outputs.get(0).get("value").get(0).asInt());
            assertEquals(2, outputs.get(1).get("value").get(0).asInt());
        } finally {
            delete(MODELS, model);
            delete(DATASETS, dataset);
            delete(FILES, recipe);
            delete(FILES, file);
        }
    }
}
