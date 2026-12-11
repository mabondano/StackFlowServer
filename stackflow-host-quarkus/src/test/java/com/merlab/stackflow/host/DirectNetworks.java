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
import com.merlab.signals.nn.distance.DistanceMetrics;
import com.merlab.signals.nn.model.RegressionModel;
import com.merlab.signals.nn.processor.ActivationFunctions;
import com.merlab.signals.nn.processor.BatchNormLayer;
import com.merlab.signals.nn.processor.ConfigPerceptronProcessor;
import com.merlab.signals.nn.processor.DefaultNeuralNetworkProcessor;
import com.merlab.signals.nn.processor.DropoutLayer;
import com.merlab.signals.nn.processor.ELUActivation;
import com.merlab.signals.nn.processor.Layer;
import com.merlab.signals.nn.processor.LeakyReLUActivation;
import com.merlab.signals.nn.processor.LinearProcessor;
import com.merlab.signals.nn.processor.LogisticRegressionProcessor;
import com.merlab.signals.nn.processor.Mode;
import com.merlab.signals.nn.processor.PReLUActivation;
import com.merlab.signals.nn.processor.VectorActivationFunctions;
import com.merlab.signals.nn.trainer.BackpropLogisticTrainer;
import com.merlab.signals.nn.trainer.BackpropLogisticTrainer2;
import com.merlab.signals.nn.trainer.LegacyLogisticTrainerAdapter;
import com.merlab.signals.nn.trainer.LinearRegressionTrainer;
import com.merlab.signals.nn.trainer.PerceptronTrainer;
import com.merlab.signals.nn.trainer.TrainingResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} for basic neural networks (E8). */
final class DirectNetworks {

    /** Classes whose examples use every method. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.nn.processor.ActivationFunctions",
            "com.merlab.signals.nn.processor.ELUActivation",
            "com.merlab.signals.nn.processor.LeakyReLUActivation",
            "com.merlab.signals.nn.processor.PReLUActivation",
            "com.merlab.signals.nn.processor.VectorActivationFunctions",
            "com.merlab.signals.nn.distance.DistanceMetrics");

    private DirectNetworks() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E8.1
        calls.put("com.merlab.signals.nn.processor.ActivationFunctions", () ->
                results(ActivationFunctions.SIGMOID.apply(0.5), ActivationFunctions.SIGMOID.derivative(0.5)));
        calls.put("com.merlab.signals.nn.processor.ELUActivation", () ->
                results(new ELUActivation(0.3).apply(-2), new ELUActivation(0.3).derivative(-2)));
        calls.put("com.merlab.signals.nn.processor.LeakyReLUActivation", () ->
                results(new LeakyReLUActivation(0.3).apply(-2), new LeakyReLUActivation(0.3).derivative(-2)));
        calls.put("com.merlab.signals.nn.processor.PReLUActivation", () ->
                results(new PReLUActivation(0.3).apply(-2), new PReLUActivation(0.3).derivative(-2)));
        // E8.2
        calls.put("com.merlab.signals.nn.processor.VectorActivationFunctions", () ->
                results((Object) VectorActivationFunctions.SOFTMAX.apply(a(1, 2, 3))));
        calls.put("com.merlab.signals.nn.distance.DistanceMetrics", () ->
                results(DistanceMetrics.euclidean(a(1, 0, 2), a(0.5, 1, 2)),
                DistanceMetrics.manhattan(a(1, 0, 2), a(0.5, 1, 2)),
                DistanceMetrics.chebyshev(a(1, 0, 2), a(0.5, 1, 2)),
                DistanceMetrics.cosine(a(1, 0, 2), a(0.5, 1, 2)),
                DistanceMetrics.hamming(a(1, 0, 2), a(0.5, 1, 2)),
                DistanceMetrics.canberra(a(1, 0, 2), a(0.5, 1, 2)),
                DistanceMetrics.brayCurtis(a(1, 0, 2), a(0.5, 1, 2)),
                DistanceMetrics.jaccard(a(1, 0, 2), a(0.5, 1, 2)),
                DistanceMetrics.sorensenDice(a(1, 0, 2), a(0.5, 1, 2)),
                DistanceMetrics.pearson(a(1, 0, 2), a(0.5, 1, 2)),
                DistanceMetrics.minkowski(a(1, 0, 2), a(0.5, 1, 2), 3),
                DistanceMetrics.mahalanobis(a(1, 0, 2), a(0.5, 1, 2), new double[][] {{1, 0, 0}, {0, 2, 0}, {0, 0, 0.5}}),
                DistanceMetrics.minkowski(a(1, 0, 2), a(0.5, 1, 2), 3), DistanceMetrics.euclidean(a(1, 0, 2), a(0.5, 1, 2))));
    }

    private static double[] a(double... values) {
        return values;
    }

    private static DataSet and() {
        return new DataSet(List.of(signal(0, 0), signal(0, 1), signal(1, 0), signal(1, 1)),
                List.of(signal(0), signal(0), signal(0), signal(1)));
    }

    /** y = 2x + 1. */
    private static DataSet line() {
        return new DataSet(List.of(signal(1), signal(2), signal(3), signal(4)),
                List.of(signal(3), signal(5), signal(7), signal(9)));
    }

    private static List<Object> logistic(BackpropLogisticTrainer trainer) {
        TrainingResult<LogisticRegressionProcessor> trained = trainer.trainWithErrors(
                new LogisticRegressionProcessor(a(0, 0), 0), and(), 20, 0.5);
        Object model = Map.of("bias", trained.model().getBias(), "weights", trained.model().getWeights());
        return results(Map.of("epochErrors", trained.epochErrors(), "model", model), model);
    }
}
