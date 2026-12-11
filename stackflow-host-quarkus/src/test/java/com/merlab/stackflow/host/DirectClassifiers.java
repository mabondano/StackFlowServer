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

import com.merlab.signals.data.DataSet;
import com.merlab.signals.experimental.ml.BasicKNearestProcessorAlternative;
import com.merlab.signals.ml.AdaBoostProcessor;
import com.merlab.signals.ml.AdaBoostTrainer;
import com.merlab.signals.ml.BayesianNetworkProcessor;
import com.merlab.signals.ml.ConditionalDecisionTreeProcessor;
import com.merlab.signals.ml.ConditionalDecisionTreeTrainer;
import com.merlab.signals.ml.DecisionTreeProcessor;
import com.merlab.signals.ml.DecisionTreeTrainer;
import com.merlab.signals.ml.GaussianNaiveBayesProcessor;
import com.merlab.signals.ml.GaussianNaiveBayesTrainer;
import com.merlab.signals.ml.GradientBoostingProcessor;
import com.merlab.signals.ml.KNearestProcessor2;
import com.merlab.signals.ml.KNearestTrainer2;
import com.merlab.signals.ml.KNearestTrainer;
import com.merlab.signals.ml.LearningVectorQuantizationProcessor;
import com.merlab.signals.ml.LinearSVMProcessor;
import com.merlab.signals.ml.MultinomialNaiveBayesProcessor;
import com.merlab.signals.ml.MultinomialNaiveBayesTrainer;
import com.merlab.signals.ml.PolynomialSVMProcessor;
import com.merlab.signals.ml.RBFSVMProcessor;
import com.merlab.signals.ml.RandomForestProcessor;
import com.merlab.signals.ml.RandomForestTrainer;
import com.merlab.signals.nn.distance.DistanceMetrics;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} for classic classification (E9). */
final class DirectClassifiers {

    /** Classes whose examples use every method. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.KNearestProcessor2",
            "com.merlab.signals.experimental.ml.BasicKNearestProcessorAlternative",
            "com.merlab.signals.ml.GaussianNaiveBayesProcessor",
            "com.merlab.signals.ml.MultinomialNaiveBayesProcessor",
            "com.merlab.signals.ml.DecisionTreeProcessor",
            "com.merlab.signals.ml.ConditionalDecisionTreeProcessor",
            "com.merlab.signals.ml.RandomForestProcessor",
            "com.merlab.signals.ml.AdaBoostProcessor",
            "com.merlab.signals.ml.GradientBoostingProcessor",
            "com.merlab.signals.ml.LinearSVMProcessor",
            "com.merlab.signals.ml.PolynomialSVMProcessor",
            "com.merlab.signals.ml.RBFSVMProcessor",
            "com.merlab.signals.ml.LearningVectorQuantizationProcessor",
            "com.merlab.signals.ml.BayesianNetworkProcessor");

    private DirectClassifiers() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E9.1
        calls.put("com.merlab.signals.ml.KNearestProcessor2 distance", () -> {
            KNearestProcessor2 model = new KNearestProcessor2(twoKinds(), 1, DistanceMetrics.Metric.MINKOWSKI, 3.0);
            return results(model.predict(signal(4.6, 1.3)), null,
                    new KNearestTrainer().train(model, threeKinds(), 1, 0.1).predict(signal(5.8, 2.2)));
        });
        calls.put("com.merlab.signals.ml.KNearestTrainer", () -> results(Map.of(), new KNearestTrainer().train(
                new KNearestProcessor2(twoKinds(), 1, DistanceMetrics.Metric.EUCLIDEAN), threeKinds(), 1, 0.1)
                .predict(signal(5.8, 2.2))));
        calls.put("com.merlab.signals.ml.KNearestTrainer2", () -> results(Map.of(), new KNearestTrainer2().train(
                new KNearestProcessor2(twoKinds(), 1, DistanceMetrics.Metric.EUCLIDEAN), threeKinds(), 1, 0.1)
                .predict(signal(5.8, 2.2))));
        calls.put("com.merlab.signals.experimental.ml.BasicKNearestProcessorAlternative", () ->
                results(new BasicKNearestProcessorAlternative(twoKinds(), 3,
                BasicKNearestProcessorAlternative.Metric.MANHATTAN).predict(signal(4.6, 1.3))));
        // E9.2
        calls.put("com.merlab.signals.ml.GaussianNaiveBayesProcessor", () -> {
            GaussianNaiveBayesProcessor model = new GaussianNaiveBayesTrainer().train(
                    new GaussianNaiveBayesProcessor(0.001), threeKinds(), 1, 0.1);
            return results(null, model.predict(signal(5.8, 2.2)), model.predict(signal(1.5, 0.2)));
        });
        calls.put("com.merlab.signals.ml.GaussianNaiveBayesTrainer", () -> {
            GaussianNaiveBayesProcessor model = new GaussianNaiveBayesTrainer().train(
                    new GaussianNaiveBayesProcessor(0.001), threeKinds(), 1, 0.1);
            return results(Map.of(), model.predict(signal(5.8, 2.2)), model.predict(signal(1.5, 0.2)));
        });
        // E9.3
        calls.put("com.merlab.signals.ml.MultinomialNaiveBayesProcessor", () -> {
            MultinomialNaiveBayesProcessor model = new MultinomialNaiveBayesTrainer().train(
                    new MultinomialNaiveBayesProcessor(1), words(), 1, 0.1);
            return results(null, model.predict(signal(2, 0, 1)), model.predict(signal(0, 4, 0)));
        });
        calls.put("com.merlab.signals.ml.MultinomialNaiveBayesTrainer", () -> {
            MultinomialNaiveBayesProcessor model = new MultinomialNaiveBayesTrainer().train(
                    new MultinomialNaiveBayesProcessor(1), words(), 1, 0.1);
            return results(Map.of(), model.predict(signal(2, 0, 1)), model.predict(signal(0, 4, 0)));
        });
        // E9.4
        calls.put("com.merlab.signals.ml.DecisionTreeProcessor", () -> {
            DecisionTreeProcessor model = new DecisionTreeTrainer().train(
                    new DecisionTreeProcessor(3, 2, 0.01), threeKinds(), 1, 0.1);
            return results(null, model.predict(signal(5.8, 2.2)), model.predict(signal(1.5, 0.2)));
        });
        calls.put("com.merlab.signals.ml.DecisionTreeTrainer", () -> {
            DecisionTreeProcessor model = new DecisionTreeTrainer().train(
                    new DecisionTreeProcessor(3, 2, 0.01), threeKinds(), 1, 0.1);
            return results(Map.of(), model.predict(signal(5.8, 2.2)), model.predict(signal(1.5, 0.2)));
        });
        // E9.5
        calls.put("com.merlab.signals.ml.ConditionalDecisionTreeProcessor", () -> {
            ConditionalDecisionTreeProcessor model = new ConditionalDecisionTreeTrainer().train(
                    new ConditionalDecisionTreeProcessor(3, 2, 0.3), threeKinds(), 1, 0.1);
            return results(null, model.predict(signal(5.8, 2.2)), model.predict(signal(1.5, 0.2)));
        });
        calls.put("com.merlab.signals.ml.ConditionalDecisionTreeTrainer", () -> {
            ConditionalDecisionTreeProcessor model = new ConditionalDecisionTreeTrainer().train(
                    new ConditionalDecisionTreeProcessor(3, 2, 0.3), threeKinds(), 1, 0.1);
            return results(Map.of(), model.predict(signal(5.8, 2.2)), model.predict(signal(1.5, 0.2)));
        });
        // E9.6
        calls.put("com.merlab.signals.ml.RandomForestProcessor features", () -> {
            RandomForestProcessor model = new RandomForestTrainer().train(
                    new RandomForestProcessor(15, 3, 2, 1, 42), threeKinds(), 1, 0.1);
            return results(null, model.predict(signal(5.8, 2.2)), model.predict(signal(1.5, 0.2)));
        });
        calls.put("com.merlab.signals.ml.RandomForestTrainer", () -> {
            RandomForestProcessor model = new RandomForestTrainer().train(
                    new RandomForestProcessor(15, 3, 2, 1, 42), threeKinds(), 1, 0.1);
            return results(Map.of(), model.predict(signal(5.8, 2.2)), model.predict(signal(1.5, 0.2)));
        });
        // E9.7
        calls.put("com.merlab.signals.ml.AdaBoostProcessor", () -> {
            AdaBoostProcessor model = new AdaBoostTrainer().train(new AdaBoostProcessor(5), twoKinds(), 1, 0.1);
            return results(null, model.predict(signal(4.6, 1.3)), model.predict(signal(1.5, 0.2)));
        });
        calls.put("com.merlab.signals.ml.AdaBoostTrainer", () -> {
            AdaBoostProcessor model = new AdaBoostTrainer().train(new AdaBoostProcessor(5), twoKinds(), 1, 0.1);
            return results(Map.of(), model.predict(signal(4.6, 1.3)), model.predict(signal(1.5, 0.2)));
        });
        // E9.8
        calls.put("com.merlab.signals.ml.GradientBoostingProcessor", () -> {
            GradientBoostingProcessor model = new GradientBoostingProcessor(50, 0.1).fit(twoKinds());
            return results(null, model.predict(signal(4.6, 1.3)), model.predict(signal(1.5, 0.2)));
        });
        // E9.9
        calls.put("com.merlab.signals.ml.LinearSVMProcessor", () -> {
            LinearSVMProcessor model = new LinearSVMProcessor(500, 0.01, 0.01).fit(twoKinds());
            return results(null, model.predict(signal(4.6, 1.3)), model.predict(signal(1.5, 0.2)),
                    model.decisionFunction(signal(4.6, 1.3)));
        });
        // E9.10
        calls.put("com.merlab.signals.ml.PolynomialSVMProcessor", () -> {
            PolynomialSVMProcessor model = new PolynomialSVMProcessor(2, 1000, 0.05, 0.001).fit(xor());
            return results(null, model.predict(signal(0, 1)), model.predict(signal(1, 1)),
                    model.decisionFunction(signal(0, 1)));
        });
        calls.put("com.merlab.signals.ml.RBFSVMProcessor distance", () -> {
            RBFSVMProcessor model = new RBFSVMProcessor(200, 0.05, 1, 0.5).fit(twoKinds());
            return results(null, model.predict(signal(4.6, 1.3)), model.predict(signal(1.5, 0.2)),
                    model.decisionFunction(signal(4.6, 1.3)));
        });
        // E9.11
        calls.put("com.merlab.signals.ml.LearningVectorQuantizationProcessor", () -> {
            LearningVectorQuantizationProcessor model = new LearningVectorQuantizationProcessor(
                    new double[][] {{2, 1}, {4, 1}}, new int[] {0, 1}, 0.1);
            model.train(new double[][] {{1.4, 0.2}, {1.3, 0.3}, {4.7, 1.4}, {4.5, 1.5}}, new int[] {0, 0, 1, 1}, 20);
            return results(null, model.predict(new double[] {4.6, 1.3}), model.predict(new double[] {1.5, 0.2}));
        });
        // E9.12
        calls.put("com.merlab.signals.ml.BayesianNetworkProcessor", () -> {
            BayesianNetworkProcessor network = new BayesianNetworkProcessor(List.of(
                    new BayesianNetworkProcessor.Node(0, new int[0], new double[] {0.2}),
                    new BayesianNetworkProcessor.Node(1, new int[] {0}, new double[] {0.4, 0.01}),
                    new BayesianNetworkProcessor.Node(2, new int[] {0, 1}, new double[] {0, 0.9, 0.8, 0.99})));
            return results(network.jointProbability(new boolean[] {true, false, true}),
                    network.posteriorProbability(0, true, Map.of(2, true)));
        });
    }

    /** Length and width of the petals of two kinds of flowers. */
    private static DataSet twoKinds() {
        return new DataSet(threeKinds().getInputs().subList(0, 4), threeKinds().getTargets().subList(0, 4));
    }

    private static DataSet threeKinds() {
        return new DataSet(List.of(signal(1.4, 0.2), signal(1.3, 0.3), signal(4.7, 1.4), signal(4.5, 1.5), signal(6, 2.5),
                signal(5.9, 2.1)), List.of(signal(0), signal(0), signal(1), signal(1), signal(2), signal(2)));
    }

    /** How often each of three words is in a message. */
    private static DataSet words() {
        return new DataSet(List.of(signal(3, 0, 1), signal(2, 0, 2), signal(0, 3, 0), signal(0, 2, 1)),
                List.of(signal(1), signal(1), signal(0), signal(0)));
    }

    private static DataSet xor() {
        return new DataSet(List.of(signal(0, 0), signal(0, 1), signal(1, 0), signal(1, 1)),
                List.of(signal(0), signal(1), signal(1), signal(0)));
    }
}
