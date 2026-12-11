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
 * Networks that store and find information, the way the REST does it (E15). To start in the IDE: Run File.
 */
public final class MemoryExample {

    private static final String NETWORK = "com.merlab.signals.nn.processor.";
    private static final String ML = "com.merlab.signals.ml.";
    private static final String DATA = "{'data':{'inputs':[[1,0,1,1,0],[0,0,1,0,1]],'targets':[[0,1,0,1,1],[0,0,0,1,0]]},"
            + "'epochs':500,'learningRate':0.02}";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private MemoryExample() {
    }

    public static void main(String[] args) {
        System.out.println("Hopfield knows 1 1 1 1 -1 -1 -1 -1 and repairs a copy with one mistake");
        show(ML + "HopfieldProcessor", null, "{}",
                action("fit", "{'patterns':[[1,1,1,1,-1,-1,-1,-1],[1,-1,1,-1,1,-1,1,-1]]}"),
                action("recall", "{'input':[1,1,1,-1,-1,-1,-1,-1],'maxIterations':10}"));
        System.out.println("\nA restricted Boltzmann machine knows 1 1 0 0 and 0 0 1 1, and completes 1 0 0 0");
        show(ML + "RestrictedBoltzmannMachineProcessor", null, "{'weights':[[0.1,0.1,-0.1,-0.1],[-0.1,-0.1,0.1,0.1]],"
                        + "'visibleBiases':[0,0,0,0],'hiddenBiases':[0,0],'temperature':1,'seed':42}",
                action("trainContrastiveDivergence", "{'data':[[1,1,0,0],[0,0,1,1]],'epochs':300,'learningRate':0.2,"
                        + "'gibbsSteps':1,'trainingSeed':7}"),
                action("reconstructionProbabilities", "{'initialVisible':[1,0,0,0],'sweeps':1}"));
        System.out.println("\nTwo networks with a memory repeat the value before; 0 1 1 0 0 should give 0 0 1 1 0");
        show(NETWORK + "NeuralTuringMachineProcessor", null, "{'memoryRows':4,'memoryWidth':1,'controllerSize':3,"
                + "'readHeadCount':1,'writeHeadCount':1,'seed':42}", action("train", DATA),
                action("predict", "{'sequence':[0,1,1,0,0]}"));
        show(NETWORK + "DifferentiableComputerProcessor", null, "{'memoryRows':4,'memoryWidth':1,'controllerSize':3,"
                + "'readHeadCount':1,'seed':42}", action("train", DATA),
                action("predict", "{'sequence':[0,1,1,0,0]}"));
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
