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
 * Words become numbers, the way the REST does it (E16). To start in the IDE: Run File.
 */
public final class TextExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private TextExample() {
    }

    public static void main(String[] args) {
        System.out.println("Bag of words: how often each word of the vocabulary appears");
        show(ML + "BagOfWordsProcessor", null, "{}",
                action("fit", "{'documents':['the cat eats fish','the dog eats meat','the cat and the dog']}"),
                action("vectorize", "{'document':'a cat and a fish'}"));
        System.out.println("\nWord2Vec: cat should be close to dog and far from car");
        show(ML + "Word2VecProcessor", null,
                "{'embeddingDimension':4,'windowSize':1,'epochs':50,'learningRate':0.05,'seed':42}",
                action("fit", "{'documents':['cat drinks milk','dog drinks milk','cat eats fish','dog eats meat',"
                        + "'car needs fuel','bus needs fuel']}"),
                action("similarity", "{'first':'cat','second':'dog'}"), action("similarity", "{'first':'cat','second':'car'}"),
                action("nearestNeighbors", "{'token':'cat','limit':2}"));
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
