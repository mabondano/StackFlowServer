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
            "com.merlab.signals.ml.ItemBasedCollaborativeFilteringProcessor");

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
    }

    /** How much three people like some films, from 1 to 5. */
    private static Map<String, Map<String, Double>> ratings() {
        return Map.of("Ana", Map.of("Matrix", 5.0, "Alien", 4.0, "Titanic", 1.0),
                "Luis", Map.of("Matrix", 5.0, "Alien", 5.0, "Dune", 4.0),
                "Eva", Map.of("Titanic", 5.0, "Notting Hill", 4.0, "Alien", 1.0));
    }
}
