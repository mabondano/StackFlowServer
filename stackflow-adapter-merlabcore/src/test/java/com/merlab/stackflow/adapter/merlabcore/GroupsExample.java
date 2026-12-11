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
 * Finds groups in points and makes many columns fewer, the way the REST does it (E10). To start in the IDE: Run File.
 */
public final class GroupsExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final String POINTS = "{'inputs':[[1,2],[1.2,1.9],[8,9],[8.2,9.1],[1.1,2.2],[7.9,8.8]],"
            + "'targets':[[0],[0],[0],[0],[0],[0]]}";

    /** Height, weight and shoe size of five people. */
    private static final String PEOPLE = "{'samples':[[170,70,42],[160,55,38],[180,85,44],[155,50,37],[175,78,43]]}";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private GroupsExample() {
    }

    public static void main(String[] args) {
        System.out.println("The group of each of six points");
        show(ML + "KMediansProcessor2", null, "{'ds':" + POINTS + ",'k':2,'maxIterations':50,'rnd':42}",
                action("fit", null));
        System.out.println("\nThe points of each group, joined step by step");
        show(ML + "HierarchicalClusteringProcessor", null, "{'ds':" + POINTS + ",'metric':'EUCLIDEAN'}",
                action("fit", "{'targetClusters':2}"));
        System.out.println("\nFive people with three numbers become points with two");
        show(ML + "PcaTransformer", null, "{'components':2}", action("fitTransform", PEOPLE));
        show(ML + "TsneTransformer", null, "{'outputDimensions':2,'perplexity':2,'iterations':300,'learningRate':10,"
                + "'seed':42}", action("fitTransform", PEOPLE));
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
