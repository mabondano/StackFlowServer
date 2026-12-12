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
 * Detecting objects and reading images with Transformers, the way the REST does it (E19). To start in the IDE: Run File.
 */
public final class VisionExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private VisionExample() {
    }

    public static void main(String[] args) {
        System.out.println("R-CNN: a window of 2 whose sum is above 1.5 is an object");
        show(ML + "RCNNProcessor", null, "{'classifier':{'kernels':[[1,1]],'biases':[-1],'stride':1,'activation':'RELU'},"
                + "'windowLength':2,'stride':1,'threshold':0.5}", action("detect", "{'input':[0,0,1,1,0,0,2,2]}"));
        System.out.println("\nVision Transformer: an image of 2 rows in patches of 2");
        show(ML + "VisionTransformerProcessor", null, "{'patchSize':2,'encoder':{'layers':[{'temperature':1,"
                + "'feedForwardScale':0.5,'feedForwardBias':0}]}}", action("encode", "{'image':[[1,2,3,4],[5,6,7,8]]}"));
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
