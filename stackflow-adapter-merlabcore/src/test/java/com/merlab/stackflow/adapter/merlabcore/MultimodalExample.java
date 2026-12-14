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
package com.merlab.stackflow.adapter.merlabcore;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmRun.Action;
import java.util.List;
import java.util.Map;

/**
 * Text, image, audio and video together, the way the REST does it (E29). To start in the IDE: Run File.
 */
public final class MultimodalExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final String NN = "com.merlab.signals.nn.processor.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private MultimodalExample() {
    }

    public static void main(String[] args) {
        System.out.println("Image and text that say almost the same thing: similarity near 1");
        show(NN + "VisionLanguageProcessor", null,
                "{'visionScale':1,'languageScale':1,'fusionBias':0,'similarityTemperature':1,"
                + "'transformer':{'temperature':1,'feedForwardScale':0.5,'feedForwardBias':0}}",
                action("similarity", "{'visionEmbedding':[1,0],'languageEmbedding':[1,0.1]}"));
        System.out.println("\nA prompt for a language model; no model is called");
        show(NN + "MultimodalLLMBoundaryProcessor", "defaults", "{'modelIdentifier':'llama3'}",
                action("buildPrompt", "{'instruction':'Describe the image','firstModality':[1,0],'secondModality':[0,1]}"));
    }

    private static Action action(String name, String data) {
        return Action.of(name, json(data));
    }

    private static void show(String algorithm, String create, String params, Action... actions) {
        AlgorithmOutcome outcome = MERLAB_CORE.runAlgorithm(
                new AlgorithmRun(algorithm, create, json(params), List.of(actions)));
        outcome.results().forEach(result -> System.out.printf("  %-27s %s%n", result.name(),
                result.errors() == null ? result.value() : "errors " + result.errors()));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> json(String text) {
        try {
            return text == null ? null : JSON.readValue(text.replace('\'', '"'), Map.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(text, e);
        }
    }
}
