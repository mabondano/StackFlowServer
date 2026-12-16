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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmRun.Action;
import com.merlab.stackflow.ports.TrainedAlgorithm;
import com.merlab.stackflow.ports.TrainedAlgorithm.Training;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A trained algorithm of MerLabCore stays and predicts many times (H2.2). */
class TrainedAlgorithmTest {

    private final MerLabCoreAdapter merLabCore = new MerLabCoreAdapter();

    private Training forest(int copies) {
        List<List<Integer>> inputs = new ArrayList<>();
        List<List<Integer>> targets = new ArrayList<>();
        for (int i = 0; i < copies; i++) {
            inputs.addAll(List.of(List.of(1, 1), List.of(1, 2), List.of(8, 8), List.of(9, 8)));
            targets.addAll(List.of(List.of(0), List.of(0), List.of(1), List.of(1)));
        }
        return merLabCore.trainAlgorithm(new AlgorithmRun("com.merlab.signals.ml.RandomForestProcessor", null,
                Map.of("treeCount", 5, "maxDepth", 3, "minSamplesSplit", 2, "seed", 42),
                List.of(Action.of("train", Map.of("data", Map.of("inputs", inputs, "targets", targets), "epochs", 1,
                        "learningRate", 0.1)))));
    }

    private static Object predict(TrainedAlgorithm model, List<?> features) {
        AlgorithmOutcome outcome = model.run(List.of(Action.of("predict", Map.of("features", features))));
        return outcome.results().get(0).value();
    }

    @Test
    void itPredictsMoreThanOnceWithWhatItHasLearned() {
        TrainedAlgorithm model = forest(1).model();
        Object large = predict(model, List.of(8.5, 8));
        Object small = predict(model, List.of(1, 1.5));
        assertTrue(!large.equals(small), large + " and " + small);
        assertEquals(large, predict(model, List.of(8.5, 8)));
        assertEquals(large, predict(forest(1).model(), List.of(8.5, 8)));
    }

    @Test
    void aWrongInputIsNamedAndTheModelStaysUsable() {
        TrainedAlgorithm model = forest(1).model();
        ValidationFailedException e = assertThrows(ValidationFailedException.class,
                () -> model.run(List.of(Action.of("predict", Map.of("wrong", 1)))));
        assertTrue(e.details().get(0).field().startsWith("predict"), e.details().toString());
        assertEquals(predict(forest(1).model(), List.of(1, 1)), predict(model, List.of(1, 1)));
    }

    @Test
    void moreKnowledgeNeedsMoreMemory() {
        long small = knn(10).bytes();
        long large = knn(1000).bytes();
        assertTrue(small > 100 && large > 16_000 && large > 10 * small, small + " and " + large);
    }

    private TrainedAlgorithm knn(int rows) {
        List<List<Integer>> inputs = new ArrayList<>();
        List<List<Integer>> targets = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            inputs.add(List.of(i, i));
            targets.add(List.of(i % 2));
        }
        return merLabCore.trainAlgorithm(new AlgorithmRun("com.merlab.signals.ml.KNearestProcessor2", null,
                Map.of("ds", Map.of("inputs", inputs, "targets", targets), "k", 3, "metric", "EUCLIDEAN"),
                List.of())).model();
    }
}
