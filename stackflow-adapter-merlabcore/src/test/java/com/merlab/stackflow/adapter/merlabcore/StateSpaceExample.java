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
 * State space models keep a memory of a sequence, the way the REST does it (E14). To start in the IDE: Run File.
 */
public final class StateSpaceExample {

    private static final String NETWORK = "com.merlab.signals.nn.processor.";
    private static final String ML = "com.merlab.signals.ml.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private StateSpaceExample() {
    }

    public static void main(String[] args) {
        System.out.println("Mamba learns to repeat the value before; 0 1 1 0 0 should give 0 0 1 1 0");
        show(ML + "MambaSequenceProcessor", "random",
                "{'inputWidth':1,'stateWidth':2,'outputWidth':1,'convolutionWidth':2,'seed':42}",
                new Action("train", json("{'sequences':[[[1],[0],[1],[1],[0]],[[0],[0],[1],[0],[1]]],"
                        + "'targets':[[[0],[1],[0],[1],[1]],[[0],[0],[0],[1],[0]]]}"), null,
                        json("{'epochs':300,'learningRate':0.05,'gradientStep':0.00001}"), null),
                action("forward", "{'sequence':[[0],[1],[1],[0],[0]]}"));
        System.out.println("\nS4: the fast average of some changes of price minus the slow one");
        show(NETWORK + "S4Processor", null, "{'stateSize':2,'decayMin':0.5,'decayMax':0.9,'seed':42}",
                action("updateParameters", "{'values':[0.5,0.9,0.5,0.1,1,-1,0]}"),
                action("predict", "{'sequence':[0,0,2,4,3,-1]}"));
        System.out.println("\nMamba: negative values are ignored, and the memory stays");
        show(NETWORK + "MambaProcessor", null, "{'stateSize':1,'decayMin':0.5,'decayMax':0.9,'seed':42}",
                action("updateParameters", "{'values':[0.5,1,1,8,8,0]}"), action("predict", "{'sequence':[1,-1,-1,2]}"));
        System.out.println("\nRetNet: two memories that forget at different speeds");
        show(NETWORK + "RetNetProcessor", null, "{'headCount':2,'retentionMin':0.5,'retentionMax':0.9,'seed':42}",
                action("updateParameters", "{'values':[0.5,0.9,1,1,1,1,0]}"), action("predict", "{'sequence':[1,0,0,0]}"));
    }

    private static Action action(String name, String data) {
        return Action.of(name, json(data));
    }

    private static void show(String algorithm, String create, String params, Action... actions) {
        AlgorithmOutcome outcome = MERLAB_CORE.runAlgorithm(
                new AlgorithmRun(algorithm, create, json(params), List.of(actions)));
        outcome.results().forEach(result -> System.out.printf("  %-16s %s%n", result.name(),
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
