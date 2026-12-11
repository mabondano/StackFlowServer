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
import com.merlab.signals.experimental.nn.processor.BasicLayerLogisticRegressionAlternative;
import com.merlab.signals.experimental.nn.processor.BasicLinearProcessorAlternative;
import com.merlab.signals.experimental.nn.processor.BasicPerceptronProcessorAlternative;
import com.merlab.signals.nn.distance.DistanceMetrics;
import com.merlab.signals.nn.model.RegressionModel;
import com.merlab.signals.nn.processor.ActivationFunctions;
import com.merlab.signals.nn.processor.BatchNormLayer;
import com.merlab.signals.nn.processor.ConfigPerceptronProcessor;
import com.merlab.signals.nn.processor.DefaultNeuralNetworkProcessor;
import com.merlab.signals.nn.processor.DropoutLayer;
import com.merlab.signals.nn.processor.ELUActivation;
import com.merlab.signals.nn.processor.Layer;
import com.merlab.signals.nn.processor.LayerLogisticRegressionProcessor;
import com.merlab.signals.nn.processor.LeakyReLUActivation;
import com.merlab.signals.nn.processor.LinearProcessor;
import com.merlab.signals.nn.processor.LogisticRegressionProcessor;
import com.merlab.signals.nn.processor.Mode;
import com.merlab.signals.nn.processor.MultiLayerPerceptronProcessor;
import com.merlab.signals.nn.processor.PReLUActivation;
import com.merlab.signals.nn.processor.VectorActivationFunctions;
import com.merlab.signals.nn.trainer.BackpropLogisticTrainer;
import com.merlab.signals.nn.trainer.BackpropLogisticTrainer2;
import com.merlab.signals.nn.trainer.BackpropMLPTrainer;
import com.merlab.signals.nn.trainer.LayerBackpropLogisticTrainer;
import com.merlab.signals.nn.trainer.LegacyLogisticTrainerAdapter;
import com.merlab.signals.nn.trainer.LegacyMLPTrainerAdapter;
import com.merlab.signals.nn.trainer.LinearRegressionTrainer;
import com.merlab.signals.nn.trainer.PerceptronTrainer;
import com.merlab.signals.nn.trainer.TrainingResult;
import com.merlab.signals.reporter.ModelInfo;
import com.merlab.signals.reporter.ModelReporter;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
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
            "com.merlab.signals.nn.distance.DistanceMetrics",
            "com.merlab.signals.nn.processor.Layer",
            "com.merlab.signals.nn.processor.DefaultNeuralNetworkProcessor",
            "com.merlab.signals.nn.manager.NeuralNetworkManager",
            "com.merlab.signals.nn.processor.ConfigPerceptronProcessor",
            "com.merlab.signals.nn.processor.LinearProcessor",
            "com.merlab.signals.nn.model.RegressionModel",
            "com.merlab.signals.nn.processor.LogisticRegressionProcessor",
            "com.merlab.signals.nn.trainer.BackpropLogisticTrainer",
            "com.merlab.signals.nn.trainer.BackpropLogisticTrainer2",
            "com.merlab.signals.nn.trainer.LegacyLogisticTrainerAdapter",
            "com.merlab.signals.nn.processor.LayerLogisticRegressionProcessor",
            "com.merlab.signals.nn.processor.MultiLayerPerceptronProcessor",
            "com.merlab.signals.reporter.ModelReporter",
            "com.merlab.signals.experimental.nn.processor.BasicIdentityActivationAlternative",
            "com.merlab.signals.experimental.nn.processor.BasicReLUActivationAlternative",
            "com.merlab.signals.experimental.nn.processor.BasicSigmoidActivationAlternative",
            "com.merlab.signals.experimental.nn.processor.BasicTanhActivationAlternative",
            "com.merlab.signals.experimental.nn.processor.BasicLayerLogisticRegressionAlternative",
            "com.merlab.signals.experimental.nn.processor.BasicLinearProcessorAlternative",
            "com.merlab.signals.experimental.nn.processor.BasicPerceptronProcessorAlternative",
            "com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer",
            "com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer2",
            "com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer3",
            "com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer4",
            "com.merlab.signals.experimental.nn.model.LinearRegressionModel",
            "com.merlab.signals.experimental.nn.model.SimpleRegressionModel");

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
        // E8.3
        calls.put("com.merlab.signals.nn.processor.Layer", () -> {
            Layer layer = new Layer(new double[][] {{0.5, -0.4}, {0.3, 0.8}, {-0.6, 0.5}}, a(0.1, -0.1, 0.2),
                    ActivationFunctions.TANH);
            List<Object> results = new ArrayList<>(results(layer.forward(a(1, 2)), layer.forward2(a(1, 2)),
                    layer.computeZ(a(1, 2)), layer.applyActivation(a(0.5, -1, 2)), layer.activationDerivative(a(0.5, -1, 2)),
                    null));
            layer.updateParameters(new double[][] {{1, 0}, {0, 1}, {1, 1}}, a(0, 0, 0.5));
            results.add(layer.forward(a(1, 2)));
            return results;
        });
        calls.put("com.merlab.signals.nn.processor.BatchNormLayer", () -> {
            BatchNormLayer layer = new BatchNormLayer(2);
            List<Object> results = new ArrayList<>();
            results.add(layer.forwardBatch(new double[][] {{1, 200}, {2, 300}, {3, 700}}));
            BatchNormLayer.BackwardResult back = layer.backwardBatch(new double[][] {{0.1, 0.2}, {0.3, -0.1}, {-0.2, 0.4}});
            results.add(Map.of("inputGradients", back.inputGradients(), "gammaGradients", back.gammaGradients(),
                    "betaGradients", back.betaGradients()));
            layer.updateAffineParameters(a(2, 1), a(0, 0.5));
            layer.setMode(Mode.INFERENCE);
            results.addAll(results(null, null, layer.forward(a(2, 300)), null));
            layer.resetRunningStatistics();
            results.add(layer.forward(a(2, 300)));
            return results;
        });
        calls.put("com.merlab.signals.nn.processor.DropoutLayer", () -> {
            DropoutLayer layer = new DropoutLayer(0.5, 42, 4);
            List<Object> results = new ArrayList<>();
            results.add(layer.forwardBatch(new double[][] {{1, 2, 3, 4}, {5, 6, 7, 8}}));
            results.add(layer.backwardBatch(new double[][] {{1, 1, 1, 1}, {1, 1, 1, 1}}));
            results.add(layer.forward(a(1, 2, 3, 4)));
            layer.setMode(Mode.INFERENCE);
            results.addAll(results(null, layer.forward(a(1, 2, 3, 4))));
            return results;
        });
        // E8.4
        calls.put("com.merlab.signals.nn.processor.DefaultNeuralNetworkProcessor", () -> results(
                new DefaultNeuralNetworkProcessor(2, 1, ActivationFunctions.RELU).predict(signal(1, 2, 3)),
                DefaultNeuralNetworkProcessor.predict2(signal(1, 2, 3))));
        calls.put("com.merlab.signals.nn.manager.NeuralNetworkManager", () -> results(signal(3, 5, 7), null));
        // E8.5
        calls.put("com.merlab.signals.nn.processor.ConfigPerceptronProcessor", () -> {
            ConfigPerceptronProcessor neuron = new PerceptronTrainer().train(
                    new ConfigPerceptronProcessor(a(0, 0), 0, ActivationFunctions.BINARY_STEP), and(), 20, 0.5);
            List<Object> results = new ArrayList<>(results(null, neuron.predict(signal(1, 1)),
                    neuron.predict(signal(0, 1)), null, null));
            neuron.setActivation(ActivationFunctions.TANH);
            neuron.updateParameters(a(1, 2), 0.5);
            results.add(neuron.predict(signal(1, 1)));
            return results;
        });
        calls.put("com.merlab.signals.nn.trainer.PerceptronTrainer", () -> {
            TrainingResult<ConfigPerceptronProcessor> trained = new PerceptronTrainer().trainWithErrors(
                    new ConfigPerceptronProcessor(a(0, 0), 0, ActivationFunctions.BINARY_STEP), and(), 20, 0.5);
            return results((Object) Map.of("epochErrors", trained.epochErrors(), "model", Map.of("activation", "BINARY_STEP",
                    "bias", trained.model().getBias(), "weights", trained.model().getWeights())));
        });
        // E8.6
        calls.put("com.merlab.signals.nn.processor.LinearProcessor", () ->
                results(new LinearProcessor(a(2, -1), 0.5).predict(signal(3, 4))));
        calls.put("com.merlab.signals.nn.model.RegressionModel", () -> results(null,
                new LinearRegressionTrainer().train(new RegressionModel(a(0), 0), line(), 1, 0.1).predict(signal(10))));
        calls.put("com.merlab.signals.nn.trainer.LinearRegressionTrainer", () -> {
            RegressionModel model = new LinearRegressionTrainer().train(new RegressionModel(a(0), 0), line(), 1, 0.1);
            Object same = Map.of("weights", model.getWeights(), "bias", model.getBias());
            return results(same, same, same);
        });
        // E8.7
        calls.put("com.merlab.signals.nn.processor.LogisticRegressionProcessor", () -> {
            LogisticRegressionProcessor model = new BackpropLogisticTrainer().train(
                    new LogisticRegressionProcessor(a(0, 0), 0), and(), 2000, 0.5);
            return results(null, model.predict(signal(1, 1)), model.predict(signal(0, 1)), null, null,
                    new LogisticRegressionProcessor(a(1, 2), 0.5).predict(signal(1, 1)));
        });
        calls.put("com.merlab.signals.nn.trainer.BackpropLogisticTrainer", () -> logistic(new BackpropLogisticTrainer()));
        calls.put("com.merlab.signals.nn.trainer.BackpropLogisticTrainer2", () -> logistic(new BackpropLogisticTrainer2()));
        calls.put("com.merlab.signals.nn.trainer.LegacyLogisticTrainerAdapter", () ->
                logistic(new LegacyLogisticTrainerAdapter()));
        // E8.8
        calls.put("com.merlab.signals.nn.processor.LayerLogisticRegressionProcessor", () -> {
            LayerLogisticRegressionProcessor model =
                    new LayerBackpropLogisticTrainer().train(oneLayer(), and(), 2000, 0.5);
            return results(null, model.predict(signal(1, 1)), model.predict(signal(0, 1)));
        });
        calls.put("com.merlab.signals.nn.trainer.LayerBackpropLogisticTrainer", () -> {
            TrainingResult<LayerLogisticRegressionProcessor> trained =
                    new LayerBackpropLogisticTrainer().trainWithErrors(oneLayer(), and(), 20, 0.5);
            return results(Map.of("epochErrors", trained.epochErrors(), "model",
                    Map.of("layer", layer(trained.model().getLayer()))), trained.finalError());
        });
        // E8.9
        calls.put("com.merlab.signals.nn.processor.MultiLayerPerceptronProcessor modes", () -> {
            MultiLayerPerceptronProcessor network = new BackpropMLPTrainer().train(twoLayers(), xor(), 5000, 0.5);
            return results(null, null, network.predict(signal(0, 1)), network.predict(signal(1, 1)), null);
        });
        calls.put("com.merlab.signals.nn.trainer.BackpropMLPTrainer", () -> multiLayer(new BackpropMLPTrainer()));
        calls.put("com.merlab.signals.nn.trainer.LegacyMLPTrainerAdapter", () -> multiLayer(new LegacyMLPTrainerAdapter()));
        // E8.12
        calls.put("com.merlab.signals.reporter.ModelReporter", () ->
                results(printed(() -> ModelReporter.report(new ModelInfo.Builder("XOR").addLayer(2, 2, "TANH")
                .addLayer(2, 1, "SIGMOID").epochs(5000).learningRate(0.5).mse(0.0009).accuracy(1).r2(0.996)
                .maxIterations(5000).addClusterCentroid(a(0, 1)).addClusterCentroid(a(1, 0)).build()))));
        // E8.13
        calls.put("com.merlab.signals.experimental.nn.processor.BasicIdentityActivationAlternative", () ->
                results(ActivationFunctions.IDENTITY.apply(0.5), ActivationFunctions.IDENTITY.derivative(0.5)));
        calls.put("com.merlab.signals.experimental.nn.processor.BasicReLUActivationAlternative", () ->
                results(ActivationFunctions.RELU.apply(0.5), ActivationFunctions.RELU.derivative(0.5)));
        calls.put("com.merlab.signals.experimental.nn.processor.BasicSigmoidActivationAlternative", () ->
                results(ActivationFunctions.SIGMOID.apply(0.5), ActivationFunctions.SIGMOID.derivative(0.5)));
        calls.put("com.merlab.signals.experimental.nn.processor.BasicTanhActivationAlternative", () ->
                results(ActivationFunctions.TANH.apply(0.5), ActivationFunctions.TANH.derivative(0.5)));
        calls.put("com.merlab.signals.experimental.nn.processor.BasicLayerLogisticRegressionAlternative", () ->
                results(new BasicLayerLogisticRegressionAlternative(
                new Layer(new double[][] {{1, -2}}, a(0.5), ActivationFunctions.SIGMOID)).predict(signal(3, 1))));
        calls.put("com.merlab.signals.experimental.nn.processor.BasicLinearProcessorAlternative", () ->
                results(new BasicLinearProcessorAlternative(a(1, -2), 0.5).predict(signal(3, 1))));
        calls.put("com.merlab.signals.experimental.nn.processor.BasicPerceptronProcessorAlternative", () ->
                results(new BasicPerceptronProcessorAlternative(a(1, -2), 0.5).predict(signal(3, 1))));
        // E8.14
        calls.put("com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer", () -> older(null));
        calls.put("com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer2", () ->
                older(ActivationFunctions.SIGMOID));
        calls.put("com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer3", () ->
                older(ActivationFunctions.IDENTITY));
        calls.put("com.merlab.signals.experimental.nn.trainer.simple.SimpleLinearRegressionTrainer4", () ->
                results(older(null).get(0)));
        calls.put("com.merlab.signals.experimental.nn.model.LinearRegressionModel", () -> results());
        calls.put("com.merlab.signals.experimental.nn.model.SimpleRegressionModel", () -> results());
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

    private static DataSet xor() {
        return new DataSet(and().getInputs(), List.of(signal(0), signal(1), signal(1), signal(0)));
    }

    private static LayerLogisticRegressionProcessor oneLayer() {
        return new LayerLogisticRegressionProcessor(
                new Layer(new double[][] {{0, 0}}, a(0), ActivationFunctions.SIGMOID));
    }

    private static MultiLayerPerceptronProcessor twoLayers() {
        return new MultiLayerPerceptronProcessor(List.of(
                new Layer(new double[][] {{0.5, -0.4}, {0.3, 0.8}}, a(0.1, -0.1), ActivationFunctions.TANH),
                new Layer(new double[][] {{0.6, -0.7}}, a(0.2), ActivationFunctions.SIGMOID)));
    }

    private static List<Object> multiLayer(BackpropMLPTrainer trainer) {
        TrainingResult<MultiLayerPerceptronProcessor> trained = trainer.trainWithErrors(twoLayers(), xor(), 20, 0.5);
        return results(Map.of("epochErrors", trained.epochErrors(), "model", Map.of("mode", "TRAIN", "layers",
                trained.model().getLayers().stream().map(DirectNetworks::layer).toList())), trained.finalError());
    }

    /** What the REST shows of a layer. */
    private static Map<String, Object> layer(Layer layer) {
        return Map.of("activation", layer.getActivation().toString(), "activationFunction", layer.getActivation().toString(),
                "biases", layer.getBiases(), "inputsPerNeuron", layer.getInputsPerNeuron(), "neurons", layer.getNeurons(),
                "weights", layer.getWeights());
    }

    /** The line 2x + 1; the older trainers calculate it the same way as the one of today. */
    private static List<Object> older(ActivationFunctions activation) {
        RegressionModel line = new LinearRegressionTrainer().train(new RegressionModel(a(0), 0), line(), 1, 0.1);
        if (activation == null) {
            return results(Map.of("weights", line.getWeights(), "bias", line.getBias()), line.predict(signal(10)));
        }
        return results(Map.of("weights", line.getWeights(), "bias", line.getBias(), "activation", activation.name()),
                new ConfigPerceptronProcessor(line.getWeights(), line.getBias(), activation).predict(signal(10)));
    }

    private static String printed(Runnable report) {
        PrintStream before = System.out;
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        System.setOut(new PrintStream(text, true, StandardCharsets.UTF_8));
        try {
            report.run();
        } finally {
            System.setOut(before);
        }
        return text.toString(StandardCharsets.UTF_8).replace(System.lineSeparator(), "\n");
    }
}
