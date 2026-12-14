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
 * The newest architectures of MerLabCore, the way the REST does it (E31). To start in the IDE: Run File.
 */
public final class FrontierExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private FrontierExample() {
    }

    public static void main(String[] args) {
        System.out.println("Deep equilibrium: state = 0.5 state + input ends at 2 times the input");
        show(ML + "DeepEquilibriumProcessor", null, "{'dimension':2,'damping':1,'tolerance':0.000001,'maxIterations':100,"
                + "'function':'x0 0.5 * x2 + x1 0.5 * x3 +'}", action("solve", "{'input':[1,2],'initialState':[0,0]}"));
        System.out.println("\nReasoning: facts 0 and 1 give fact 2");
        show(ML + "NeuralSymbolicReasoningProcessor", null,
                "{'propositionCount':3,'activationThreshold':0.5,'rules':[{'premises':[0,1],'conclusion':2}]}",
                action("reason", "{'neuralEvidence':[0.9,0.7,0],'initialFacts':[false,false,false]}"));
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
