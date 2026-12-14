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

import com.merlab.signals.ml.KANFunctionLayerProcessor;
import com.merlab.signals.ml.KANFunctionLayerTrainer;
import com.merlab.signals.nn.processor.CapsuleNetworkProcessor;
import com.merlab.signals.nn.processor.HypernetworkProcessor;
import com.merlab.signals.nn.processor.MetaLearningNetworkProcessor;
import com.merlab.signals.nn.processor.NASGeneratedNetworkProcessor;
import com.merlab.signals.nn.processor.NeuralModuleNetworkProcessor;
import com.merlab.signals.nn.processor.RelationNetworkProcessor;
import com.merlab.signals.nn.processor.SiameseNetworkProcessor;
import com.merlab.signals.nn.processor.TripletNetworkProcessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} that compares, composes and learns to learn (E28). */
final class DirectCompare {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.nn.processor.SiameseNetworkProcessor",
            "com.merlab.signals.nn.processor.TripletNetworkProcessor",
            "com.merlab.signals.nn.processor.RelationNetworkProcessor",
            "com.merlab.signals.nn.processor.CapsuleNetworkProcessor",
            "com.merlab.signals.nn.processor.NeuralModuleNetworkProcessor",
            "com.merlab.signals.nn.processor.HypernetworkProcessor",
            "com.merlab.signals.nn.processor.MetaLearningNetworkProcessor",
            "com.merlab.signals.nn.processor.NASGeneratedNetworkProcessor",
            "com.merlab.signals.ml.KANFunctionLayerProcessor",
            "com.merlab.signals.ml.KANFunctionLayerTrainer");

    private DirectCompare() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E28.1
        calls.put("com.merlab.signals.nn.processor.SiameseNetworkProcessor", () -> {
            SiameseNetworkProcessor model = new SiameseNetworkProcessor(2, 2, 1, 7);
            List<Object> results = new ArrayList<>(results(model.predict(signal(1, 0, 1, 0.1)), model.encode(v(1, 0)),
                    model.similarity(v(1, 0), v(1, 0.1)), null));
            model.updateParameters(v(1, 0, 0, 1, 0, 0));
            results.add(model.distance(v(1, 0), v(0, 1)));
            return results;
        });
        // E28.2
        calls.put("com.merlab.signals.nn.processor.TripletNetworkProcessor", () -> {
            TripletNetworkProcessor model = new TripletNetworkProcessor(2, 2, 0.5, 7);
            List<Object> results = new ArrayList<>(results(model.predict(signal(1, 0, 1, 0.1, 0, 1)), model.encode(v(1, 0)),
                    model.distance(v(1, 0), v(0, 1)), null));
            model.updateParameters(v(1, 0, 0, 1, 0, 0));
            results.add(model.loss(v(1, 0), v(1, 0.1), v(0, 1)));
            return results;
        });
        // E28.3
        calls.put("com.merlab.signals.nn.processor.RelationNetworkProcessor", () -> {
            RelationNetworkProcessor model = new RelationNetworkProcessor(1, 3, 7);
            double[][] objects = {{1}, {2}};
            List<Object> results = new ArrayList<>(results(model.predict(signal(1, 2)), model.forward(objects), null));
            model.updateParameters(v(1, 0, 0, 1, 0, 0, 0, 0, 0, 1, 1, 1, 0));
            results.add(model.forward(objects));
            return results;
        });
        // E28.4
        calls.put("com.merlab.signals.nn.processor.CapsuleNetworkProcessor", () -> {
            CapsuleNetworkProcessor model = new CapsuleNetworkProcessor(2, 1, 2, 2, 3, 7);
            List<Object> results = new ArrayList<>(results(model.predict(signal(1, 0.5)),
                    model.forward(new double[][] {{1}, {0.5}}), null));
            model.updateParameters(v(1, 0, 0, 1, 0, 1, 1, 0));
            results.add(model.predict(signal(1, 0.5)));
            return results;
        });
        // E28.5
        calls.put("com.merlab.signals.nn.processor.NeuralModuleNetworkProcessor", () -> {
            NeuralModuleNetworkProcessor model = new NeuralModuleNetworkProcessor(1, List.of(
                    new NeuralModuleNetworkProcessor.Node(NeuralModuleNetworkProcessor.affine(new double[][] {{1},
                            {-1}}, v(0, 0))),
                    new NeuralModuleNetworkProcessor.Node(NeuralModuleNetworkProcessor.relu(), 0),
                    new NeuralModuleNetworkProcessor.Node(NeuralModuleNetworkProcessor.sum(), 1)), 2);
            return results(model.predict(signal(-2, 3)), model.predictVectors(signal(-2, 3)), model.forward(v(-2)),
                    null, null, null, null);
        });
        // E28.6
        calls.put("com.merlab.signals.nn.processor.HypernetworkProcessor", () -> {
            HypernetworkProcessor model = new HypernetworkProcessor(1, 2, 1, 7);
            List<Object> results = new ArrayList<>(results(model.generateParameters(v(1)), model.apply(v(1), v(1, 2)),
                    model.predict(signal(1, 1, 2)), null));
            model.updateParameters(v(1, 0, 1, 0, 0, 0));
            results.add(model.generateParameters(v(2)));
            return results;
        });
        // E28.7
        calls.put("com.merlab.signals.nn.processor.MetaLearningNetworkProcessor", () -> {
            MetaLearningNetworkProcessor model = new MetaLearningNetworkProcessor(1, 5, 0.1, 7);
            double[][] supportX = {{1}, {2}};
            List<Object> results = new ArrayList<>(results(model.predict(signal(1, 2, 3)),
                    model.adaptAndPredict(supportX, v(2, 4), v(3)), null));
            model.updateParameters(v(1, 0));
            results.add(model.adaptAndPredict(supportX, v(2, 4), v(3)));
            return results;
        });
        // E28.8
        calls.put("com.merlab.signals.nn.processor.NASGeneratedNetworkProcessor", () -> {
            NASGeneratedNetworkProcessor model = new NASGeneratedNetworkProcessor(new int[] {1, 2, 4}, 7);
            return results(model.search(new double[][] {{0}, {1}, {2}, {3}}, v(0, 1, 4, 9)), model.predict(signal(2)));
        });
        // E28.9
        calls.put("com.merlab.signals.ml.KANFunctionLayerProcessor", () -> {
            KANFunctionLayerProcessor model = new KANFunctionLayerProcessor(2, 2, new double[][] {{1, 0}, {0, 1}}, 0);
            List<Object> results = new ArrayList<>(results(model.apply(v(2, 3)), null));
            model.updateCoefficients(new double[][] {{1, 1}, {0, 0}}, 1);
            results.add(model.apply(v(2, 3)));
            return results;
        });
        calls.put("com.merlab.signals.ml.KANFunctionLayerTrainer", () -> {
            List<double[]> inputs = List.of(v(0), v(1), v(2), v(3));
            KANFunctionLayerTrainer.TrainingResult result = new KANFunctionLayerTrainer(0.001).train(1, 2, inputs, v(0,
                    1, 4, 9));
            return results(Map.of("model", DirectGraphNetwork.model(result.model()), "loss", result.loss(), "regularization",
                    result.regularization()), KANFunctionLayerTrainer.meanSquaredError(
                    new KANFunctionLayerProcessor(1, 2, new double[][] {{0, 1}}, 0), inputs, v(0, 1, 4, 9)));
        });
    }

    private static double[] v(double... values) {
        return values;
    }
}
