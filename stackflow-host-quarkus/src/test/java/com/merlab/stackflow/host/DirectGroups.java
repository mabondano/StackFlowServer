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

import com.merlab.signals.core.Signal;
import com.merlab.signals.data.DataSet;
import com.merlab.signals.ml.AdaptiveResonanceTheoryProcessor;
import com.merlab.signals.ml.HierarchicalClusteringProcessor;
import com.merlab.signals.ml.KMediansProcessor2;
import com.merlab.signals.ml.Pca2DTransformer;
import com.merlab.signals.ml.PcaTransformer;
import com.merlab.signals.ml.SOMProcessor2;
import com.merlab.signals.ml.TsneTransformer;
import com.merlab.signals.nn.distance.DistanceMetrics.Metric;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} that finds groups or makes many columns fewer (E10). */
final class DirectGroups {

    /** Classes whose examples use every method. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.KMediansProcessor2",
            "com.merlab.signals.ml.HierarchicalClusteringProcessor",
            "com.merlab.signals.ml.SOMProcessor2",
            "com.merlab.signals.ml.AdaptiveResonanceTheoryProcessor",
            "com.merlab.signals.ml.PcaTransformer",
            "com.merlab.signals.ml.Pca2DTransformer",
            "com.merlab.signals.ml.TsneTransformer",
            "com.merlab.signals.experimental.ml.Fixed2DTsneAlternative");

    private DirectGroups() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E10.1
        calls.put("com.merlab.signals.ml.KMediansProcessor2", () ->
                results((Object) new KMediansProcessor2(points(), 2, 50, new Random(42)).fit()));
        // E10.2
        calls.put("com.merlab.signals.ml.HierarchicalClusteringProcessor", () ->
                groups(new HierarchicalClusteringProcessor(points(), Metric.EUCLIDEAN), 2));
        calls.put("com.merlab.signals.ml.HierarchicalClusteringProcessor distance", () ->
                groups(new HierarchicalClusteringProcessor(points(), Metric.MINKOWSKI, 3.0), 3));
        // E10.3
        calls.put("com.merlab.signals.ml.SOMProcessor2", () -> results((Object) null));
        // E10.4
        calls.put("com.merlab.signals.ml.AdaptiveResonanceTheoryProcessor", () -> {
            AdaptiveResonanceTheoryProcessor model = new AdaptiveResonanceTheoryProcessor(4, 0.6, 1);
            return results(model.learnAll(new double[][] {{1, 1, 0, 0}, {1, 1, 0, 0}, {0, 0, 1, 1}}),
                    model.learn(new double[] {0, 1, 1, 1}), model.predict(new double[] {1, 0, 0, 0}));
        });
        // E10.5
        calls.put("com.merlab.signals.ml.PcaTransformer", () -> {
            PcaTransformer model = new PcaTransformer(2).fit(people());
            return results(null, model.transform(signal(165, 60, 40)), new PcaTransformer(2).fitTransform(people()));
        });
        calls.put("com.merlab.signals.ml.Pca2DTransformer", () -> {
            Pca2DTransformer model = new Pca2DTransformer().fit(points().getInputs());
            return results(null, model.transform(signal(5, 5)), new Pca2DTransformer().fitTransform(points().getInputs()));
        });
        // E10.6
        calls.put("com.merlab.signals.ml.TsneTransformer", () ->
                results(new TsneTransformer(2, 2, 300, 10, 42).fitTransform(people())));
        calls.put("com.merlab.signals.experimental.ml.Fixed2DTsneAlternative", () ->
                results(new TsneTransformer(2, 2, 300, 10, 42).fitTransform(people())));
    }

    /** Two groups of three points. */
    private static DataSet points() {
        return new DataSet(List.of(signal(1, 2), signal(1.2, 1.9), signal(8, 9), signal(8.2, 9.1), signal(1.1, 2.2),
                signal(7.9, 8.8)), Collections.nCopies(6, signal(0)));
    }

    /** Height, weight and shoe size. */
    private static List<Signal> people() {
        return List.of(signal(170, 70, 42), signal(160, 55, 38), signal(180, 85, 44), signal(155, 50, 37),
                signal(175, 78, 43));
    }

    private static List<Object> groups(HierarchicalClusteringProcessor model, int groups) {
        return results(model.fit(groups).stream().map(group -> Map.of("indices", group.indices)).toList());
    }
}
