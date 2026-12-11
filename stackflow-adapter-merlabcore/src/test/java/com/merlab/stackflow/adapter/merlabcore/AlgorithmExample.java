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

import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmRun.Action;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import java.util.List;
import java.util.Map;

/**
 * Runs K-Means the way the REST does it, and shows what every algorithm asks for (E4.7). To start in the IDE: Run File.
 */
public final class AlgorithmExample {

    private static final String K_MEANS = "com.merlab.signals.ml.KMeansProcessor2";

    private AlgorithmExample() {
    }

    public static void main(String[] args) {
        MerLabCoreAdapter merLabCore = new MerLabCoreAdapter();

        AlgorithmOutcome outcome = merLabCore.runAlgorithm(new AlgorithmRun(K_MEANS, null,
                Map.of("k", 2, "maxIters", 100, "seed", 42),
                List.of(Action.of("fit", Map.of("inputs",
                        List.of(List.of(1.0, 2.0), List.of(1.1, 1.9), List.of(8.0, 9.0), List.of(8.2, 9.1)))))));
        System.out.println("K-Means");
        System.out.println("  groups:  " + outcome.state().get("labels"));
        System.out.println("  centers: " + outcome.state().get("centroids"));

        int usable = 0;
        for (CatalogEntry entry : merLabCore.catalog()) {
            if (entry.kind() == CatalogEntry.Kind.ALGORITHM) {
                usable += entry.executable() ? 1 : 0;
                System.out.println();
                System.out.println(entry.name() + (entry.executable() ? "" : "   (needs a formula, not possible yet)"));
                AlgorithmShape shape = merLabCore.describeAlgorithm(entry.id());
                shape.create().forEach(call -> System.out.println("  create " + text(call)));
                shape.actions().forEach(call -> System.out.println("  action " + text(call)));
            }
        }
        System.out.println();
        System.out.println(usable + " algorithms can be used");
    }

    private static String text(AlgorithmShape.Call call) {
        return call.name() + " " + text(call.inputs())
                + (call.trainerInputs().isEmpty() ? "" : "   trainerParams " + text(call.trainerInputs()));
    }

    private static List<String> text(List<AlgorithmShape.Input> inputs) {
        return inputs.stream().map(input -> input.name() + ": " + input.type()).toList();
    }
}
