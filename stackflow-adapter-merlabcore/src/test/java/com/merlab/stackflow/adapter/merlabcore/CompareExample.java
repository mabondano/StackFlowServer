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
 * Networks that compare, compose and learn to learn, the way the REST does it (E28). To start in the IDE: Run File.
 */
public final class CompareExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final String NN = "com.merlab.signals.nn.processor.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private CompareExample() {
    }

    public static void main(String[] args) {
        System.out.println("Siamese network: close inputs give a similarity near 1");
        show(NN + "SiameseNetworkProcessor", null, "{'inputWidth':2,'embeddingWidth':2,'distanceScale':1,'seed':7}",
                action("similarity", "{'left':[1,0],'right':[1,0.1]}"));
        System.out.println("\nKAN: a sum of curves, here 2 + 3 * 3 = 11");
        show(ML + "KANFunctionLayerProcessor", null, "{'inputWidth':2,'degree':2,'coefficients':[[1,0],[0,1]],'bias':0}",
                action("apply", "{'input':[2,3]}"));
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
