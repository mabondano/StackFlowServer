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
package com.merlab.stackflow.host;

import static com.merlab.stackflow.host.DirectAlgorithms.results;
import static com.merlab.stackflow.host.DirectAlgorithms.signal;

import com.merlab.signals.ml.DQNProcessor;
import com.merlab.signals.ml.GeneticAlgorithmProcessor;
import com.merlab.signals.ml.ItemBasedCollaborativeFilteringProcessor;
import com.merlab.signals.ml.SimulatedAnnealingProcessor;
import com.merlab.signals.ml.TabularQLearningProcessor;
import com.merlab.signals.ml.UserBasedCollaborativeFilteringProcessor;
import com.merlab.signals.nn.processor.ActivationFunctions;
import com.merlab.signals.nn.processor.Layer;
import com.merlab.signals.nn.processor.MultiLayerPerceptronProcessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} that recommends, looks for the best or learns from rewards (E11). */
final class DirectSearches {

    /** Classes whose examples use every method. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.AprioriProcessor",
            "com.merlab.signals.ml.EclatProcessor",
            "com.merlab.signals.ml.UserBasedCollaborativeFilteringProcessor",
            "com.merlab.signals.ml.ItemBasedCollaborativeFilteringProcessor",
            "com.merlab.signals.ml.GeneticAlgorithmProcessor",
            "com.merlab.signals.ml.SimulatedAnnealingProcessor",
            "com.merlab.signals.ml.TabularQLearningProcessor",
            "com.merlab.signals.ml.DQNProcessor");

    private DirectSearches() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E11.2
        calls.put("com.merlab.signals.ml.EclatProcessor", () -> results((Object) null));
        // E11.3
        calls.put("com.merlab.signals.ml.UserBasedCollaborativeFilteringProcessor", () ->
                results(null, new UserBasedCollaborativeFilteringProcessor().fit(ratings()).recommend("Ana", 2, 2).stream()
                .map(one -> Map.of("item", one.item(), "score", one.score())).toList()));
        calls.put("com.merlab.signals.ml.ItemBasedCollaborativeFilteringProcessor", () ->
                results(null, new ItemBasedCollaborativeFilteringProcessor().fit(ratings()).recommend("Ana", 2, 2).stream()
                .map(one -> Map.of("item", one.item(), "score", one.score())).toList()));
        // E11.4
        calls.put("com.merlab.signals.ml.GeneticAlgorithmProcessor", () -> {
            GeneticAlgorithmProcessor.Result best = new GeneticAlgorithmProcessor(12, 2, 40, 0.8, 0.2, 42).optimize(
                    x -> 0 - (x[0] - 0.5) * (x[0] - 0.5) - (x[1] + 0.25) * (x[1] + 0.25));
            return results(Map.of("bestChromosome", best.bestChromosome(), "bestFitness", best.bestFitness(),
                    "generations", best.generations()));
        });
        // E11.5
        calls.put("com.merlab.signals.ml.SimulatedAnnealingProcessor", () -> {
            SimulatedAnnealingProcessor.Result best = new SimulatedAnnealingProcessor(20, 1, 0.01, 0.85, 7).optimize(
                    new double[] {0, 0}, x -> 0 - (x[0] - 1) * (x[0] - 1) - (x[1] - 1) * (x[1] - 1),
                    x -> new double[] {x[0] + 0.1, x[1] + 0.1});
            return results(Map.of("bestState", best.bestState(), "bestObjective", best.bestObjective(),
                    "iterations", best.iterations()));
        });
        // E11.6
        calls.put("com.merlab.signals.ml.TabularQLearningProcessor", () -> {
            int[][] next = {{0, 1}, {0, 2}, {1, 3}, {3, 3}};
            double[][] rewards = {{0, 0}, {0, 0}, {0, 1}, {0, 0}};
            boolean[] end = {false, false, false, true};
            TabularQLearningProcessor model =
                    new TabularQLearningProcessor(4, 2, 0.5, 0.9, 0.2, 200, 20, 42).fit(next, rewards, end);
            List<Object> results = new ArrayList<>(results(null, model.bestAction(0), model.qValue(2, 1), null));
            results.add(model.fitFrom(0, next, rewards, end).qValue(0, 1));
            return results;
        });
        // E11.7
        calls.put("com.merlab.signals.ml.DQNProcessor", () -> {
            DQNProcessor model = new DQNProcessor(new MultiLayerPerceptronProcessor(List.of(
                    new Layer(new double[][] {{0.1, 0}, {0, 0.1}}, new double[] {0, 0}, ActivationFunctions.IDENTITY))),
                    10, 2, 0.1, 0.9, 0.1, 2, 42);
            model.remember(signal(1, 0), 1, 1, signal(1, 0), true);
            model.remember(signal(0, 1), 0, 1, signal(0, 1), true);
            return results(null, null, model.trainStep(), model.trainStep(), model.trainStep(),
                    model.selectAction(signal(1, 0)), model.bestAction(signal(1, 0)), model.qValues(signal(1, 0)));
        });
    }

    /** How much three people like some films, from 1 to 5. */
    private static Map<String, Map<String, Double>> ratings() {
        return Map.of("Ana", Map.of("Matrix", 5.0, "Alien", 4.0, "Titanic", 1.0),
                "Luis", Map.of("Matrix", 5.0, "Alien", 5.0, "Dune", 4.0),
                "Eva", Map.of("Titanic", 5.0, "Notting Hill", 4.0, "Alien", 1.0));
    }
}
