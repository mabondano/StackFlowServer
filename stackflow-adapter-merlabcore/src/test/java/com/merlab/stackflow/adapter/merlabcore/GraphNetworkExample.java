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
 * Complete graph networks, the way the REST does it (E24). To start in the IDE: Run File.
 */
public final class GraphNetworkExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final String GRAPH = "{'nodeCount':3,'nodeFeatures':[[1,0],[0,1],[1,1]],"
            + "'edges':[{'source':0,'target':1},{'source':1,'target':2}]}";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private GraphNetworkExample() {
    }

    public static void main(String[] args) {
        System.out.println("Graph convolutional network: it learns the targets 0.5, 1 and 1.5");
        show(ML + "GraphConvolutionalNetworkProcessor", null, "{'layers':[{'weight':1,'bias':0,'activation':'IDENTITY'}]}",
                new Action("train", json("{'graph':" + GRAPH + ",'targets':[[0.5,0.5],[1,1],[1.5,1.5]]}"), null,
                        json("{'epochs':200,'learningRate':0.1}"), null),
                action("encode", "{'graph':" + GRAPH + "}"));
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
