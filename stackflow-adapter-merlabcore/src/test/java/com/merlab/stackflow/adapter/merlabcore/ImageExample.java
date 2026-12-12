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
 * Convolutional networks, the way the REST does it (E18): a signal stands for a row of pixels. To start in the IDE: Run File.
 */
public final class ImageExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private ImageExample() {
    }

    public static void main(String[] args) {
        System.out.println("Two filters: the first finds where the signal rises, the second smooths it");
        show(ML + "ConvolutionalNeuralNetworkProcessor", null,
                "{'kernels':[[-1,1],[0.5,0.5]],'biases':[0,0],'stride':1,'activation':'RELU'}",
                action("apply", "{'input':[0,0,1,1,0,0]}"));
        System.out.println("\nLeNet: the first number says that the signal has a step");
        show(ML + "LeNetProcessor", null, "{'convolutionLayers':[{'kernels':[[[-1,1]],[[0.5,0.5]]],'biases':[0,0],"
                + "'stride':1,'activation':'RELU'}],'outputWeights':[[1,0],[0,1]],'outputBiases':[0,0]}",
                action("predict", "{'input':[0,0,1,1,0,0]}"), action("predict", "{'input':[1,1,1,1,1,1]}"));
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
