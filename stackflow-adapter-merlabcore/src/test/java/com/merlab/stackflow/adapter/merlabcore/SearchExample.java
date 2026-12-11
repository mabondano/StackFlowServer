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
 * Recommends, looks for the best and learns from rewards, the way the REST does it (E11). To start in the IDE: Run File.
 */
public final class SearchExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private SearchExample() {
    }

    public static void main(String[] args) {
        System.out.println("Films for Ana");
        show(ML + "UserBasedCollaborativeFilteringProcessor", null, "{}", action("fit", "{'inputRatings':{'Ana':{'Matrix':5,"
                + "'Alien':4,'Titanic':1},'Luis':{'Matrix':5,'Alien':5,'Dune':4},'Eva':{'Titanic':5,'Alien':1}}}"),
                action("recommend", "{'userId':'Ana','neighborCount':2,'limit':2}"));
        System.out.println("\nThe two numbers with the highest -(x0 - 0.5)^2 - (x1 + 0.25)^2, written in RPN");
        show(ML + "GeneticAlgorithmProcessor", null, "{'populationSize':30,'chromosomeLength':2,'generations':100,"
                + "'crossoverRate':0.8,'mutationRate':0.2,'seed':42}", action("optimize",
                "{'fitness':'0 x0 0.5 - x0 0.5 - * - x1 0.25 + x1 0.25 + * -'}"));
        System.out.println("\nA corridor of 4 places with a reward at the end: 1 means to the right");
        show(ML + "TabularQLearningProcessor", null, "{'stateCount':4,'actionCount':2,'learningRate':0.5,"
                + "'discountFactor':0.9,'explorationRate':0.2,'episodes':200,'maxSteps':20,'seed':42}",
                action("fit", "{'nextStates':[[0,1],[0,2],[1,3],[3,3]],'rewards':[[0,0],[0,0],[0,1],[0,0]],"
                        + "'terminalStates':[false,false,false,true]}"), action("bestAction", "{'state':0}"));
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
