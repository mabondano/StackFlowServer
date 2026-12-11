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
 * Which kind of flower is it? Seven ways to learn it from the same six flowers, the way the REST does it (E9). To start in
 * the IDE: Run File.
 */
public final class ClassifiersExample {

    private static final String ML = "com.merlab.signals.ml.";

    /** Length and width of the petals; the kinds are 0, 1 and 2. */
    private static final String THREE = "{'inputs':[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5],[6.0,2.5],[5.9,2.1]],"
            + "'targets':[[0],[0],[1],[1],[2],[2]]}";
    private static final String TWO = "{'inputs':[[1.4,0.2],[1.3,0.3],[4.7,1.4],[4.5,1.5]],'targets':[[0],[0],[1],[1]]}";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private ClassifiersExample() {
    }

    public static void main(String[] args) {
        System.out.println("A flower of 5.8 x 2.2, with three kinds to choose (2 is right)");
        show(ML + "KNearestProcessor2", null, "{'ds':" + THREE + ",'k':1,'metric':'EUCLIDEAN'}",
                action("predict", "{'query':[5.8,2.2]}"));
        for (String name : List.of("GaussianNaiveBayes", "DecisionTree", "RandomForest")) {
            learn(name, THREE, "train", ",'epochs':1,'learningRate':0.1", "[5.8,2.2]");
        }
        System.out.println("\nA flower of 4.6 x 1.3, with two kinds to choose (1 is right)");
        learn("AdaBoost", TWO, "train", ",'epochs':1,'learningRate':0.1", "[4.6,1.3]");
        for (String name : List.of("LinearSVM", "RBFSVM")) {
            learn(name, TWO, "fit", "", "[4.6,1.3]");
        }
    }

    private static void learn(String name, String flowers, String how, String more, String flower) {
        System.out.println(name);
        show(ML + name + "Processor", null, "{}", action(how, "{'data':" + flowers + more + "}"),
                action("predict", "{'features':" + flower + "}"));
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
