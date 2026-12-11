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
 * Networks with memory learn to repeat the value before, the way the REST does it (E13). To start in the IDE: Run File.
 */
public final class RecurrentExample {

    private static final String NETWORK = "com.merlab.signals.nn.processor.";
    private static final String DATA = "{'data':{'inputs':[[1,0,1,1,0],[0,0,1,0,1]],'targets':[[0,1,0,1,1],[0,0,0,1,0]]},"
            + "'epochs':2000,'learningRate':0.3}";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private RecurrentExample() {
    }

    public static void main(String[] args) {
        System.out.println("Input 0 1 1 0 0; each network should answer 0 0 1 1 0");
        for (String network : new String[] {"ElmanRNNProcessor", "LSTMProcessor", "GRUProcessor"}) {
            System.out.println("\n" + network);
            show(NETWORK + network, null, "{'hiddenSize':4,'seed':42}", action("train", DATA),
                    action("predict", "{'sequence':[0,1,1,0,0]}"));
        }
        System.out.println("\nThe same with a fast part and a slow part");
        show(NETWORK + "ClockworkRNNProcessor", null, "{'periods':[1,2],'moduleWidths':[3,2],'seed':42}",
                action("train", DATA), action("predict", "{'sequence':[0,1,1,0,0]}"));
    }

    private static Action action(String name, String data) {
        return Action.of(name, json(data));
    }

    private static void show(String algorithm, String create, String params, Action... actions) {
        AlgorithmOutcome outcome = MERLAB_CORE.runAlgorithm(
                new AlgorithmRun(algorithm, create, json(params), List.of(actions)));
        outcome.results().forEach(result -> System.out.printf("  %-14s %s%n", result.name(),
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
