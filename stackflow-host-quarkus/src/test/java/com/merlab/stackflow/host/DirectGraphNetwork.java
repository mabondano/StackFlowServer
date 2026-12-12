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
import com.merlab.signals.ml.GatedGraphNeuralNetworkProcessor;
import com.merlab.signals.ml.GraphAttentionNetworkProcessor;
import com.merlab.signals.ml.GraphAttentionNetworkTrainer;
import com.merlab.signals.ml.GraphAttentionProcessor;
import com.merlab.signals.ml.GraphConvolutionProcessor;
import com.merlab.signals.ml.GraphConvolutionalNetworkProcessor;
import com.merlab.signals.ml.GraphConvolutionalNetworkTrainer;
import com.merlab.signals.ml.GraphDataSet;
import com.merlab.signals.ml.GraphFeatureAutoencoderProcessor;
import com.merlab.signals.ml.GraphFeatureAutoencoderTrainer;
import com.merlab.signals.ml.GraphFoundationProcessor;
import com.merlab.signals.ml.GraphFoundationTrainer;
import com.merlab.signals.ml.GraphIsomorphismNetworkProcessor;
import com.merlab.signals.ml.GraphIsomorphismNetworkTrainer;
import com.merlab.signals.ml.GraphIsomorphismProcessor;
import com.merlab.signals.ml.GraphNeuralODEProcessor;
import com.merlab.signals.ml.GraphNeuralODETrainer;
import com.merlab.signals.ml.GraphSAGENetworkProcessor;
import com.merlab.signals.ml.GraphSAGENetworkTrainer;
import com.merlab.signals.ml.GraphSAGEProcessor;
import com.merlab.signals.ml.GraphTransformerProcessor;
import com.merlab.signals.ml.GraphTransformerTrainer;
import com.merlab.signals.ml.GraphVariationalAutoencoderProcessor;
import com.merlab.signals.ml.GraphVariationalAutoencoderTrainer;
import com.merlab.signals.ml.HeterogeneousGraphNeuralNetworkProcessor;
import com.merlab.signals.ml.MessagePassingProcessor;
import com.merlab.signals.ml.MultimodalGraphNeuralNetworkProcessor;
import com.merlab.signals.ml.RelationalGraphConvolutionProcessor;
import com.merlab.signals.ml.TemporalGraphNeuralNetworkProcessor;
import com.merlab.signals.nn.processor.ActivationFunctions;
import com.merlab.signals.nn.processor.MultimodalProcessor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with complete graph networks (E24). */
final class DirectGraphNetwork {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.GraphConvolutionalNetworkProcessor",
            "com.merlab.signals.ml.GraphConvolutionalNetworkTrainer",
            "com.merlab.signals.ml.GraphSAGENetworkProcessor",
            "com.merlab.signals.ml.GraphSAGENetworkTrainer",
            "com.merlab.signals.ml.GraphAttentionNetworkProcessor",
            "com.merlab.signals.ml.GraphAttentionNetworkTrainer",
            "com.merlab.signals.ml.GraphIsomorphismNetworkProcessor",
            "com.merlab.signals.ml.GraphIsomorphismNetworkTrainer",
            "com.merlab.signals.ml.GraphFeatureAutoencoderProcessor",
            "com.merlab.signals.ml.GraphFeatureAutoencoderTrainer",
            "com.merlab.signals.ml.GraphVariationalAutoencoderProcessor",
            "com.merlab.signals.ml.GraphVariationalAutoencoderTrainer",
            "com.merlab.signals.ml.GraphTransformerProcessor",
            "com.merlab.signals.ml.GraphTransformerTrainer",
            "com.merlab.signals.ml.GraphFoundationProcessor",
            "com.merlab.signals.ml.GraphFoundationTrainer",
            "com.merlab.signals.ml.GatedGraphNeuralNetworkProcessor",
            "com.merlab.signals.ml.RelationalGraphConvolutionProcessor",
            "com.merlab.signals.ml.HeterogeneousGraphNeuralNetworkProcessor",
            "com.merlab.signals.ml.TemporalGraphNeuralNetworkProcessor",
            "com.merlab.signals.ml.GraphNeuralODEProcessor",
            "com.merlab.signals.ml.GraphNeuralODETrainer",
            "com.merlab.signals.ml.MultimodalGraphNeuralNetworkProcessor");

    private static final List<Signal> TARGETS = List.of(signal(0.5, 0.5), signal(1, 1), signal(1.5, 1.5));
    private static final double[][] IDENTITY = {{1, 0}, {0, 1}};
    private static final double[][] NO_NOISE = {{0}, {0}, {0}};
    private static final Map<String, Double> TYPE_WEIGHTS = Map.of("user", 1.0, "item", 0.5);
    private static final Map<String, Double> BUYS_WEIGHT = Map.of("buys", 1.0);
    private static final List<String> TYPES = List.of("user", "item", "item");
    private static final List<HeterogeneousGraphNeuralNetworkProcessor.TypedEdge> BUYS =
            List.of(new HeterogeneousGraphNeuralNetworkProcessor.TypedEdge(0, 1, "buys"));
    private static final List<GraphNeuralODETrainer.TrajectorySample> SAMPLES =
            List.of(new GraphNeuralODETrainer.TrajectorySample(graph(), List.of(graph(), graph2())));

    private DirectGraphNetwork() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E24.1
        calls.put("com.merlab.signals.ml.GraphConvolutionalNetworkProcessor", () -> {
            GraphConvolutionalNetworkProcessor model = new GraphConvolutionalNetworkProcessor(
                    List.of(new GraphConvolutionProcessor(1, 0, GraphConvolutionProcessor.Activation.IDENTITY)));
            List<Signal> before = model.encode(graph());
            GraphConvolutionalNetworkTrainer.TrainingResult result = new GraphConvolutionalNetworkTrainer(200,
                    0.1).train(model, graph(), TARGETS);
            return results(before, Map.of("loss", result.loss(), "epochs", result.epochs()), result.model().encode(graph()));
        });
        calls.put("com.merlab.signals.ml.GraphConvolutionalNetworkTrainer", () -> {
            GraphConvolutionalNetworkTrainer.TrainingResult result = new GraphConvolutionalNetworkTrainer(200,
                    0.1).train(new GraphConvolutionalNetworkProcessor(List.of(new GraphConvolutionProcessor(1, 0,
                    GraphConvolutionProcessor.Activation.IDENTITY))), graph(), TARGETS);
            return results(Map.of("model", model(result.model()), "loss", result.loss(), "epochs", result.epochs()));
        });
        // E24.2
        calls.put("com.merlab.signals.ml.GraphSAGENetworkProcessor classes", () -> {
            GraphSAGENetworkProcessor model = new GraphSAGENetworkProcessor(
                    List.of(new GraphSAGEProcessor(new double[][] {{1, 0, 0.5, 0}, {0, 1, 0, 0.5}}, new double[] {0, 0},
                    GraphSAGEProcessor.Activation.IDENTITY)));
            List<Signal> before = model.encode(graph());
            GraphSAGENetworkTrainer.TrainingResult result = new GraphSAGENetworkTrainer(200, 0.1).train(model, graph(),
                    TARGETS);
            return results(before, Map.of("loss", result.loss(), "epochs", result.epochs()), result.model().encode(graph()));
        });
        calls.put("com.merlab.signals.ml.GraphSAGENetworkTrainer", () -> {
            GraphSAGENetworkTrainer.TrainingResult result = new GraphSAGENetworkTrainer(200,
                    0.1).train(new GraphSAGENetworkProcessor(List.of(new GraphSAGEProcessor(new double[][] {{1, 0, 0.5,
                    0}, {0, 1, 0, 0.5}}, new double[] {0, 0},
                    GraphSAGEProcessor.Activation.IDENTITY))), graph(), TARGETS);
            return results(Map.of("model", model(result.model()), "loss", result.loss(), "epochs", result.epochs()));
        });
        // E24.3
        calls.put("com.merlab.signals.ml.GraphAttentionNetworkProcessor", () -> {
            GraphAttentionNetworkProcessor model = new GraphAttentionNetworkProcessor(
                    List.of(new GraphAttentionProcessor(1)));
            List<Signal> before = model.encode(graph());
            GraphAttentionNetworkTrainer.TrainingResult result = new GraphAttentionNetworkTrainer(200, 0.1).train(model,
                    graph(), TARGETS);
            return results(before, Map.of("loss", result.loss(), "epochs", result.epochs()), result.model().encode(graph()));
        });
        calls.put("com.merlab.signals.ml.GraphAttentionNetworkTrainer", () -> {
            GraphAttentionNetworkTrainer.TrainingResult result = new GraphAttentionNetworkTrainer(200,
                    0.1).train(new GraphAttentionNetworkProcessor(List.of(new GraphAttentionProcessor(1))), graph(),
                    TARGETS);
            return results(Map.of("model", model(result.model()), "loss", result.loss(), "epochs", result.epochs()));
        });
        // E24.4
        calls.put("com.merlab.signals.ml.GraphIsomorphismNetworkProcessor", () -> {
            GraphIsomorphismNetworkProcessor model = new GraphIsomorphismNetworkProcessor(
                    List.of(new GraphIsomorphismProcessor(0, new double[][] {{1, 0}, {0, 1}}, new double[] {0, 0},
                    GraphIsomorphismProcessor.Activation.IDENTITY)));
            List<Signal> before = model.encode(graph());
            GraphIsomorphismNetworkTrainer.TrainingResult result = new GraphIsomorphismNetworkTrainer(200,
                    0.05).train(model, graph(), TARGETS);
            return results(before, Map.of("loss", result.loss(), "epochs", result.epochs()), result.model().encode(graph()));
        });
        calls.put("com.merlab.signals.ml.GraphIsomorphismNetworkTrainer", () -> {
            GraphIsomorphismNetworkTrainer.TrainingResult result = new GraphIsomorphismNetworkTrainer(200,
                    0.05).train(new GraphIsomorphismNetworkProcessor(List.of(new GraphIsomorphismProcessor(0,
                    new double[][] {{1, 0}, {0, 1}}, new double[] {0, 0},
                    GraphIsomorphismProcessor.Activation.IDENTITY))), graph(), TARGETS);
            return results(Map.of("model", model(result.model()), "loss", result.loss(), "epochs", result.epochs()));
        });
        // E24.5
        calls.put("com.merlab.signals.ml.GraphFeatureAutoencoderProcessor", () -> {
            GraphFeatureAutoencoderProcessor model = new GraphFeatureAutoencoderProcessor(new double[][] {{0.25, 0.25,
                    0.25, 0.25}}, new double[] {0},
                    new double[][] {{1}, {1}}, new double[] {0, 0}, GraphFeatureAutoencoderProcessor.Activation.IDENTITY);
            List<Signal> before = model.reconstruct(graph());
            GraphFeatureAutoencoderTrainer.TrainingResult result = new GraphFeatureAutoencoderTrainer(300,
                    0.1).train(model, graph());
            return results(before, Map.of("loss", result.loss(), "epochs", result.epochs()),
                    result.model().reconstruct(graph()));
        });
        calls.put("com.merlab.signals.ml.GraphFeatureAutoencoderTrainer", () -> {
            GraphFeatureAutoencoderTrainer.TrainingResult result = new GraphFeatureAutoencoderTrainer(300,
                    0.1).train(new GraphFeatureAutoencoderProcessor(new double[][] {{0.25, 0.25, 0.25, 0.25}},
                    new double[] {0},
                    new double[][] {{1}, {1}}, new double[] {0, 0},
                            GraphFeatureAutoencoderProcessor.Activation.IDENTITY), graph());
            return results(Map.of("model", model(result.model()), "loss", result.loss(), "epochs", result.epochs()));
        });
        // E24.6
        calls.put("com.merlab.signals.ml.GraphVariationalAutoencoderProcessor", () -> {
            GraphVariationalAutoencoderProcessor model = new GraphVariationalAutoencoderProcessor(new double[][] {{0.25,
                    0.25, 0.25, 0.25}}, new double[] {0},
                    new double[][] {{0, 0, 0, 0}}, new double[] {-4}, new double[][] {{1}, {1}}, new double[] {0, 0});
            GraphVariationalAutoencoderTrainer.TrainingResult result = new GraphVariationalAutoencoderTrainer(300, 0.05,
                    0.1, 7)
                    .train(model, graph());
            return results(model.reconstruct(graph(), NO_NOISE), model.evaluate(graph(), NO_NOISE, 1),
                    Map.of("reconstructionLoss", result.reconstructionLoss(), "klLoss", result.klLoss(), "totalLoss",
                            result.totalLoss(), "epochs", result.epochs()),
                    result.model().evaluate(graph(), NO_NOISE, 1));
        });
        calls.put("com.merlab.signals.ml.GraphVariationalAutoencoderTrainer", () -> {
            GraphVariationalAutoencoderTrainer.TrainingResult result = new GraphVariationalAutoencoderTrainer(300, 0.05,
                    0.1, 7)
                    .train(new GraphVariationalAutoencoderProcessor(new double[][] {{0.25, 0.25, 0.25, 0.25}},
                            new double[] {0},
                    new double[][] {{0, 0, 0, 0}}, new double[] {-4}, new double[][] {{1}, {1}}, new double[] {0, 0}),
                            graph());
            return results(Map.of("model", model(result.model()), "reconstructionLoss", result.reconstructionLoss(),
                    "klLoss", result.klLoss(), "totalLoss", result.totalLoss(), "epochs", result.epochs()));
        });
        // E24.7
        calls.put("com.merlab.signals.ml.GraphTransformerProcessor", () -> {
            GraphTransformerProcessor model = new GraphTransformerProcessor(IDENTITY, IDENTITY, IDENTITY, 1,
                    GraphTransformerProcessor.Activation.IDENTITY);
            List<Signal> before = model.propagate(graph());
            GraphTransformerTrainer.TrainingResult result = new GraphTransformerTrainer(200, 0.1).train(model, graph(),
                    TARGETS);
            return results(before, Map.of("loss", result.loss(), "epochs", result.epochs()),
                    result.model().propagate(graph()));
        });
        calls.put("com.merlab.signals.ml.GraphTransformerTrainer", () -> {
            GraphTransformerTrainer.TrainingResult result = new GraphTransformerTrainer(200,
                    0.1).train(new GraphTransformerProcessor(IDENTITY, IDENTITY, IDENTITY, 1,
                    GraphTransformerProcessor.Activation.IDENTITY), graph(), TARGETS);
            return results(Map.of("model", model(result.model()), "loss", result.loss(), "epochs", result.epochs()));
        });
        // E24.8
        calls.put("com.merlab.signals.ml.GraphFoundationProcessor", () -> {
            GraphFoundationProcessor model = new GraphFoundationProcessor(List.of(new GraphTransformerProcessor(IDENTITY,
                    IDENTITY, IDENTITY, 1, GraphTransformerProcessor.Activation.IDENTITY)));
            Signal before = model.encode(graph());
            GraphFoundationTrainer.TrainingResult result = new GraphFoundationTrainer(200, 0.1).train(model,
                    List.of(graph(), graph2()),
                    List.of(signal(1, 1), signal(0, 0)));
            return results(before, Map.of("loss", result.loss(), "epochs", result.epochs()), result.model().encode(graph()),
                    result.model().encode(graph2()));
        });
        calls.put("com.merlab.signals.ml.GraphFoundationTrainer", () -> {
            GraphFoundationTrainer.TrainingResult result = new GraphFoundationTrainer(200, 0.1).train(
                    new GraphFoundationProcessor(List.of(new GraphTransformerProcessor(IDENTITY, IDENTITY, IDENTITY, 1,
                            GraphTransformerProcessor.Activation.IDENTITY))), List.of(graph(), graph2()),
                            List.of(signal(1, 1), signal(0, 0)));
            return results(Map.of("model", model(result.model()), "loss", result.loss(), "epochs", result.epochs()));
        });
        // E24.9
        calls.put("com.merlab.signals.ml.GatedGraphNeuralNetworkProcessor", () -> {
            GatedGraphNeuralNetworkProcessor model = new GatedGraphNeuralNetworkProcessor(2, 0.5, 0.5, 0, 0.5, 0.5, 0,
                    1, 1, 0);
            return results(model.encode(graph()), model.encodeSteps(graph()));
        });
        calls.put("com.merlab.signals.ml.GatedGraphNeuralNetworkProcessor random",
                () -> results(GatedGraphNeuralNetworkProcessor.randomModel(2, 7, 0.5).encode(graph())));
        // E24.10
        calls.put("com.merlab.signals.ml.RelationalGraphConvolutionProcessor", () -> {
            RelationalGraphConvolutionProcessor model = new RelationalGraphConvolutionProcessor(Map.of("friend", 1.0,
                    "rival", -1.0), 1, 0,
                    RelationalGraphConvolutionProcessor.Activation.IDENTITY);
            return results(model.propagate(graph(), List.of(edge(0, 1, "friend"), edge(1, 2, "rival"))),
                    model.propagateSteps(graph(), List.of(edge(0, 1, "friend")), 2), model.relationWeight("rival"));
        });
        calls.put("com.merlab.signals.ml.RelationalGraphConvolutionProcessor random",
                () -> results(RelationalGraphConvolutionProcessor.randomModel(List.of("friend", "rival"), 1, 0,
                RelationalGraphConvolutionProcessor.Activation.IDENTITY, 7, 0.5).relationWeight("rival")));
        calls.put("com.merlab.signals.ml.HeterogeneousGraphNeuralNetworkProcessor", () -> {
            HeterogeneousGraphNeuralNetworkProcessor model = new HeterogeneousGraphNeuralNetworkProcessor(TYPE_WEIGHTS,
                    BUYS_WEIGHT, 0);
            return results(model(model.propagate(graph(), TYPES, BUYS)),
                    model.propagateSteps(graph(), TYPES, BUYS, 2).stream().map(DirectGraphNetwork::model).toList(),
                    model.graphEmbedding(graph(), TYPES, BUYS));
        });
        calls.put("com.merlab.signals.ml.HeterogeneousGraphNeuralNetworkProcessor tanh",
                () -> results(new HeterogeneousGraphNeuralNetworkProcessor(TYPE_WEIGHTS, BUYS_WEIGHT, 0,
                ActivationFunctions.TANH::apply)
                .graphEmbedding(graph(), TYPES, BUYS)));
        calls.put("com.merlab.signals.ml.HeterogeneousGraphNeuralNetworkProcessor random",
                () -> results(HeterogeneousGraphNeuralNetworkProcessor.randomModel(List.of("user", "item"),
                List.of("buys"), 7, 0.5)
                .graphEmbedding(graph(), TYPES, BUYS)));
        // E24.11
        calls.put("com.merlab.signals.ml.TemporalGraphNeuralNetworkProcessor", () -> {
            TemporalGraphNeuralNetworkProcessor model = new TemporalGraphNeuralNetworkProcessor(
                    new MessagePassingProcessor(1, 0.5, 0, MessagePassingProcessor.Activation.IDENTITY), 0.5, 0.5, 0,
                    TemporalGraphNeuralNetworkProcessor.Activation.IDENTITY);
            List<GraphDataSet> snapshots = List.of(graph(), graph2());
            return results(model.encodeLast(snapshots), model.encodeTrajectory(snapshots), model.graphEmbedding(snapshots),
                    model.timeSteps(snapshots));
        });
        calls.put("com.merlab.signals.ml.TemporalGraphNeuralNetworkProcessor random",
                () -> results(TemporalGraphNeuralNetworkProcessor.randomModel(7, 0.5).graphEmbedding(List.of(graph(),
                graph2()))));
        // E24.12
        calls.put("com.merlab.signals.ml.GraphNeuralODEProcessor", () -> {
            GraphNeuralODEProcessor model = ode();
            GraphNeuralODETrainer.TrainingResult result = new GraphNeuralODETrainer(50, 0.1).train(model, SAMPLES);
            return results(model.integrate(graph()).stream().map(DirectGraphNetwork::model).toList(),
                    model(model.finalGraph(graph())), model.graphEmbedding(graph()),
                    Map.of("loss", result.loss(), "epochs", result.epochs()), model(result.model().finalGraph(graph())));
        });
        calls.put("com.merlab.signals.ml.GraphNeuralODEProcessor random",
                () -> results(GraphNeuralODEProcessor.randomModel(0.1, 1, 7, 0.5).graphEmbedding(graph())));
        calls.put("com.merlab.signals.ml.GraphNeuralODETrainer", () -> {
            GraphNeuralODETrainer.TrainingResult result = new GraphNeuralODETrainer(50, 0.1).train(ode(), SAMPLES);
            return results(GraphNeuralODETrainer.meanSquaredError(ode(), SAMPLES),
                    Map.of("model", model(result.model()), "loss", result.loss(), "epochs", result.epochs()));
        });
        // E24.13
        calls.put("com.merlab.signals.ml.MultimodalGraphNeuralNetworkProcessor", () -> {
            MultimodalGraphNeuralNetworkProcessor model = new MultimodalGraphNeuralNetworkProcessor(
                    new MultimodalProcessor(1, 1, 0, 1),
                    new MessagePassingProcessor(1, 0.5, 0, MessagePassingProcessor.Activation.IDENTITY), 1);
            List<Signal> second = List.of(signal(1, 1), signal(0, 0), signal(1, 0));
            return results(model(model.encode(graph(), second)), model.embed(graph(), second));
        });
    }

    /** 3 nodes with 2 values each; edges from 0 to 1 and from 1 to 2. */
    private static GraphDataSet graph() {
        return withFeatures(signal(1, 0), signal(0, 1), signal(1, 1));
    }

    /** The same graph a moment later. */
    private static GraphDataSet graph2() {
        return withFeatures(signal(0.9, 0.1), signal(0.1, 0.9), signal(0.9, 0.9));
    }

    private static GraphDataSet withFeatures(Signal... features) {
        return new GraphDataSet(3, List.of(features), List.of(new GraphDataSet.Edge(0, 1), new GraphDataSet.Edge(1, 2)));
    }

    private static RelationalGraphConvolutionProcessor.RelationalEdge edge(int source, int target, String relation) {
        return new RelationalGraphConvolutionProcessor.RelationalEdge(source, target, relation);
    }

    /** What the REST writes for a model: its state, with the models and constants inside it written the same way. */
    static Object model(Object value) {
        if (value instanceof Enum<?> constant) {
            return constant.name();
        }
        if (value instanceof List<?> list) {
            return list.stream().map(DirectGraphNetwork::model).toList();
        }
        if (value == null || value instanceof Signal || value.getClass().isRecord()
                || !value.getClass().getName().startsWith("com.merlab.")) {
            return value;
        }
        Map<String, Object> state = new HashMap<>();
        for (Method method : value.getClass().getDeclaredMethods()) {
            if (Modifier.isPublic(method.getModifiers()) && method.getParameterCount() == 0
                    && method.getReturnType() != void.class) {
                String name = method.getName().startsWith("get")
                        ? method.getName().substring(3, 4).toLowerCase() + method.getName().substring(4) : method.getName();
                try {
                    state.put(name, model(method.invoke(value)));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return state;
    }

    private static GraphNeuralODEProcessor ode() {
        return new GraphNeuralODEProcessor(0.1, 1, -1, 0.5, 0);
    }
}
