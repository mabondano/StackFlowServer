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
 * Science and physics, the way the REST does it (E26). To start in the IDE: Run File.
 */
public final class PhysicsExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private PhysicsExample() {
    }

    public static void main(String[] args) {
        System.out.println("PINN: the equation dy/dt = -y is a formula in RPN; x0 is the time, x1 the state");
        show(ML + "PhysicsResidualProcessor", null, "{'dynamics':'x1 -1 *'}",
                action("residuals", "{'times':[0,1],'predictedStates':[1,0.5]}"),
                action("train", "{'solution':'x1 x2 x0 * + x3 x0 * x0 * +','initialParameters':[0,0,0],"
                        + "'collocationTimes':[0,0.25,0.5,0.75,1],'boundaries':[{'time':0,'value':1,'weight':1}],"
                        + "'epochs':500,'learningRate':0.1,'derivativeStep':0.001,'parameterStep':0.001}"));
        System.out.println("\nHamiltonian network: a spring keeps its energy");
        show(ML + "HamiltonianNeuralNetworkProcessor", null,
                "{'degreesOfFreedom':1,'timeStep':0.1,'steps':5,'gradientStep':0.0001,'hamiltonian':"
                + "{'class':'HamiltonianNeuralNetworkProcessor.quadraticHamiltonian','mass':1,'springConstant':1}}",
                action("energy", "{'position':[1],'momentum':[0]}"));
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
