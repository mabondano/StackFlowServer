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
package com.merlab.stackflow.contract.model;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link ModelDTO} and {@link ModelFileDTO}. */
class ModelDTOTest {

    @Test
    void modelReadsTheDocumentedJson() {
        ModelDTO model = new ModelDTO(2L, "EURUSD regimes", null, "MERLABCORE", "kmeans", "READY", 3,
                Map.of("inertia", 12.4), "2026-12-05T12:00:00Z");
        String json = "{\"id\":2,\"name\":\"EURUSD regimes\",\"origin\":\"MERLABCORE\",\"algorithm\":\"kmeans\","
                + "\"status\":\"READY\",\"version\":3,\"metrics\":{\"inertia\":12.4},\"createdAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(model, fromJson(json, ModelDTO.class));
        assertEquals(json, toJson(model));
        assertValid(model);
        assertTrue(model.usable());
        assertFalse(model.remote());
    }

    @Test
    void requestAndRemoteModels() {
        ModelDTO request = ModelDTO.request("voice classifier", "MODELFORGE", "audio-cnn");
        assertEquals("{\"name\":\"voice classifier\",\"origin\":\"MODELFORGE\",\"algorithm\":\"audio-cnn\"}",
                toJson(request));
        assertEquals(request, roundTrip(request, ModelDTO.class));
        assertValid(request);
        assertTrue(request.remote());
        assertFalse(request.usable());
        ModelDTO training = new ModelDTO(5L, "voice classifier", "first try", "MODELFORGE", "audio-cnn", "TRAINING",
                null, null, "2026-12-05T12:00:00Z");
        assertEquals(training, roundTrip(training, ModelDTO.class));
        assertValid(training);
    }

    @Test
    void everyStatusIsAccepted() {
        for (String status : ModelDTO.STATUS_PATTERN.split("[|]")) {
            assertValid(new ModelDTO(2L, "m", null, "MERLABCORE", "kmeans", status, null, null, "t"));
        }
    }

    @Test
    void modelFieldsAreChecked() {
        assertEquals(Set.of("id", "name", "origin", "algorithm", "status", "version"),
                violatedFields(new ModelDTO(0L, " ", null, "OLLAMA", "", "DONE", 0, null, null)));
        assertEquals(Set.of("description", "algorithm"), violatedFields(new ModelDTO(null, "m", "d".repeat(4_001),
                "MERLABCORE", "a".repeat(101), null, null, null, null)));
    }

    @Test
    void fileReadsTheDocumentedJsonAndAttachIsARequest() {
        ModelFileDTO file = new ModelFileDTO(11L, 2L, 3, "json", "f-81c2", 5_120L, "2026-12-05T12:00:00Z");
        String json = "{\"id\":11,\"modelId\":2,\"version\":3,\"format\":\"json\",\"fileId\":\"f-81c2\","
                + "\"sizeBytes\":5120,\"createdAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(file, fromJson(json, ModelFileDTO.class));
        assertEquals(json, toJson(file));
        assertValid(file);
        ModelFileDTO attach = ModelFileDTO.attach("7", "onnx");
        assertEquals("{\"format\":\"onnx\",\"fileId\":\"7\"}", toJson(attach));
        assertEquals(attach, roundTrip(attach, ModelFileDTO.class));
        for (String format : new String[] {"safetensors", "gguf", "pt", "tar.gz", "merlab-v1"}) {
            assertValid(ModelFileDTO.attach("7", format));
        }
    }

    @Test
    void fileFieldsAreChecked() {
        assertEquals(Set.of("id", "modelId", "version", "format", "fileId", "sizeBytes"),
                violatedFields(new ModelFileDTO(0L, 0L, 0, "ONNX", " ", -1L, null)));
        assertEquals(Set.of("format"), violatedFields(ModelFileDTO.attach("7", ".hidden")));
        assertEquals(Set.of("format"), violatedFields(ModelFileDTO.attach("7", "x".repeat(51))));
    }
}
