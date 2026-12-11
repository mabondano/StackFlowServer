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
 * Neurons that learn, the way the REST does it (E8): a perceptron and a logistic regression learn AND, a linear
 * regression finds a line. To start in the IDE: Run File.
 */
public final class NeuronsExample {

    private static final String NN = "com.merlab.signals.nn.";
    private static final String AND = "{'data':{'inputs':[[0,0],[0,1],[1,0],[1,1]],'targets':[[0],[0],[0],[1]]},";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private NeuronsExample() {
    }

    public static void main(String[] args) {
        System.out.println("Sigmoid of 0.5");
        show(NN + "processor.ActivationFunctions", "SIGMOID", null, action("apply", "{'x':0.5}"));
        System.out.println("\nA perceptron learns AND; train gives the error every 2 epochs");
        show(NN + "processor.ConfigPerceptronProcessor", null, "{'weights':[0,0],'bias':0,'activation':'BINARY_STEP'}",
                new Action("train", json(AND + "'epochs':20,'learningRate':0.5}"), null, null, 2),
                action("predict", "{'features':[1,1]}"), action("predict", "{'features':[0,1]}"));
        System.out.println("\nA logistic regression learns AND as a probability");
        show(NN + "processor.LogisticRegressionProcessor", null, "{'weights':[0,0],'bias':0}",
                new Action("train", json(AND + "'epochs':2000,'learningRate':0.5}"), null, null, 400),
                action("predict", "{'features':[1,1]}"), action("predict", "{'features':[0,1]}"));
        System.out.println("\nA linear regression finds 2x + 1");
        show(NN + "model.RegressionModel", null, "{'weights':[0],'bias':0}", action("train", "{'dataSet':{'inputs':"
                + "[[1],[2],[3],[4]],'targets':[[3],[5],[7],[9]]},'epochs':1,'learningRate':0.1}"),
                action("predict", "{'features':[10]}"));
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
