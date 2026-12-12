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
 * Attention and Transformers, the way the REST does it (E17). To start in the IDE: Run File.
 */
public final class AttentionExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private AttentionExample() {
    }

    public static void main(String[] args) {
        System.out.println("Self-attention: each value takes mostly the largest one");
        show(ML + "SelfAttentionProcessor", null, "{'temperature':1}", action("apply", "{'input':[1,2,3,10]}"));
        System.out.println("\nMixture of experts: the first expert adds, the second subtracts");
        show(ML + "MixtureOfExpertsProcessor", null, "{'inputDimension':2,'outputDimension':1,"
                + "'experts':['x0 x1 +','x0 x1 -'],'routingWeights':[[1,0],[0,1]]}",
                action("predict", "{'input':[5,1]}"), action("predict", "{'input':[1,5]}"));
        System.out.println("\nTrainer: two experts learn |x|");
        show(ML + "TrainableMixtureOfExpertsTrainer", null, "{'epochs':500,'learningRate':0.3,'gradientStep':0.0001}",
                action("train", "{'initial':{'class':'TrainableMixtureOfExpertsProcessor.random','inputDimension':1,"
                        + "'outputDimension':1,'expertCount':2,'topK':1,'seed':1,'scale':0.5},"
                        + "'inputs':[[-2],[-1],[1],[2]],'targets':[[2],[1],[1],[2]]}"));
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
