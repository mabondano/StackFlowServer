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
import com.merlab.signals.ml.EGNNProcessor;
import com.merlab.signals.ml.EquivariantNeuralNetworkProcessor;
import com.merlab.signals.ml.GeometricDeepLearningProcessor;
import com.merlab.signals.ml.GraphDataSet;
import com.merlab.signals.ml.MeshDataSet;
import com.merlab.signals.ml.MeshNeuralNetworkProcessor;
import com.merlab.signals.ml.PointNetPlusPlusProcessor;
import com.merlab.signals.ml.PointNetProcessor;
import com.merlab.signals.ml.PointNetProcessor.FeatureActivation;
import com.merlab.signals.ml.SE3TransformerProcessor;
import com.merlab.signals.ml.TensorFieldNetworkProcessor;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with geometry, point clouds and meshes (E25). */
final class DirectGeometry {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.PointNetProcessor",
            "com.merlab.signals.ml.PointNetPlusPlusProcessor",
            "com.merlab.signals.ml.GeometricDeepLearningProcessor",
            "com.merlab.signals.ml.EquivariantNeuralNetworkProcessor",
            "com.merlab.signals.ml.EGNNProcessor",
            "com.merlab.signals.ml.SE3TransformerProcessor",
            "com.merlab.signals.ml.TensorFieldNetworkProcessor",
            "com.merlab.signals.ml.MeshNeuralNetworkProcessor");

    /** Two point clouds: one spread along x (class 0), one along y (class 1). */
    private static final List<Signal> A = List.of(signal(0, 0), signal(1, 0), signal(0, 0.2));
    private static final List<Signal> B = List.of(signal(0, 0), signal(0, 1), signal(0.2, 0));
    private static final int[] LABELS = {0, 1};
    private static final List<Signal> XYZ = List.of(signal(0, 0, 0), signal(1, 0, 0), signal(0, 1, 0));

    private DirectGeometry() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E25.1
        calls.put("com.merlab.signals.ml.PointNetProcessor", () -> {
            PointNetProcessor model = new PointNetProcessor(new double[][] {{1, 0}, {0, 1}}, new double[] {0, 0},
                    new double[][] {{1, -1}, {-1, 1}},
                    new double[] {0, 0}, FeatureActivation.RELU);
            return results(model.pointFeatures(A), model.globalFeatures(A), model.logits(A), model.probabilities(A),
                    model.predict(B),
                    model.accuracy(List.of(A, B), LABELS), null, model.fit(List.of(A, B), LABELS, 100, 0.1).predict(A));
        });
        calls.put("com.merlab.signals.ml.PointNetProcessor random", () -> results(PointNetProcessor.randomModel(2, 3, 2,
                7, 0.5, FeatureActivation.RELU).predict(A)));
        // E25.2
        calls.put("com.merlab.signals.ml.PointNetPlusPlusProcessor", () -> {
            PointNetPlusPlusProcessor model = new PointNetPlusPlusProcessor(2, 2, 2,
                    new PointNetProcessor(new double[][] {{1, 0, 0}, {0, 1, 0}},
                    new double[] {0, 0}, new double[][] {{1, -1}, {-1, 1}}, new double[] {0, 0}, FeatureActivation.RELU));
            return results(model.localRegions(A), model.abstractPointCloud(A), model.globalFeatures(A),
                    model.probabilities(A),
                    model.predict(A), model.accuracy(List.of(A, B), LABELS), null,
                    model.fit(List.of(A, B), LABELS, 100, 0.1).accuracy(List.of(A, B), LABELS));
        });
        calls.put("com.merlab.signals.ml.PointNetPlusPlusProcessor random",
                () -> results(PointNetPlusPlusProcessor.randomModel(2, 2, 2, 3, 2, 7, 0.5,
                FeatureActivation.RELU).predict(A)));
        // E25.3
        calls.put("com.merlab.signals.ml.GeometricDeepLearningProcessor", () -> {
            GeometricDeepLearningProcessor model = new GeometricDeepLearningProcessor(1, 0.5, 1, 0);
            return results(DirectGraphNetwork.model(model.propagate(graph(), XYZ)),
                    DirectGraphNetwork.model(model.propagateSteps(graph(), XYZ, 2)),
                            edges(model.geometricEdgeWeights(graph(), XYZ)),
                    model.graphEmbedding(graph(), XYZ), model.distance(signal(0, 0, 0), signal(3, 4, 0)));
        });
        calls.put("com.merlab.signals.ml.GeometricDeepLearningProcessor random",
                () -> results(GeometricDeepLearningProcessor.randomModel(7, 0.5, 1).graphEmbedding(graph(), XYZ)));
        calls.put("com.merlab.signals.ml.EquivariantNeuralNetworkProcessor", () -> {
            EquivariantNeuralNetworkProcessor model = new EquivariantNeuralNetworkProcessor(1, 0.5, 0.1, 1, 0);
            return results(moved(model.forward(graph(), XYZ)), model.forwardSteps(graph(), XYZ,
                    2).stream().map(DirectGeometry::moved).toList(),
                    model.graphEmbedding(graph(), XYZ), model.radialWeight(signal(0, 0, 0), signal(1, 0, 0)));
        });
        calls.put("com.merlab.signals.ml.EquivariantNeuralNetworkProcessor random",
                () -> results(EquivariantNeuralNetworkProcessor.randomModel(7, 0.5, 1).graphEmbedding(graph(), XYZ)));
        // E25.4
        calls.put("com.merlab.signals.ml.EGNNProcessor", () -> {
            EGNNProcessor model = new EGNNProcessor(1, 0.5, 0.5, 0.1, 1, 0);
            return results(moved(model.forward(graph(), XYZ)), model.forwardSteps(graph(), XYZ,
                    2).stream().map(DirectGeometry::moved).toList(),
                    model.graphEmbedding(graph(), XYZ), model.edgeGate(signal(1, 0), signal(0, 1), signal(0, 0, 0),
                            signal(1, 0, 0)));
        });
        calls.put("com.merlab.signals.ml.EGNNProcessor random", () -> results(EGNNProcessor.randomModel(7, 0.5,
                1).graphEmbedding(graph(), XYZ)));
        // E25.5
        calls.put("com.merlab.signals.ml.SE3TransformerProcessor", () -> {
            SE3TransformerProcessor model = new SE3TransformerProcessor(1, 1, 1, 0.1, 0.5, 0);
            return results(moved(model.forward(graph(), XYZ)), model.forwardSteps(graph(), XYZ,
                    2).stream().map(DirectGeometry::moved).toList(),
                    model.attentionWeights(graph(), XYZ, 1), model.graphEmbedding(graph(), XYZ));
        });
        calls.put("com.merlab.signals.ml.SE3TransformerProcessor random",
                () -> results(SE3TransformerProcessor.randomModel(7, 0.5).graphEmbedding(graph(), XYZ)));
        // E25.6
        calls.put("com.merlab.signals.ml.TensorFieldNetworkProcessor", () -> {
            TensorFieldNetworkProcessor model = new TensorFieldNetworkProcessor(1, 0.5, 0.5, 1, 0);
            return results(field(model.forward(graph(), XYZ)), model.forwardSteps(graph(), XYZ,
                    2).stream().map(DirectGeometry::field).toList(),
                    edges(model.radialEdgeWeights(graph(), XYZ)), model.tensorNorms(graph(), XYZ),
                            model.graphEmbedding(graph(), XYZ));
        });
        calls.put("com.merlab.signals.ml.TensorFieldNetworkProcessor random",
                () -> results(TensorFieldNetworkProcessor.randomModel(7, 0.5, 1).graphEmbedding(graph(), XYZ)));
        // E25.7
        calls.put("com.merlab.signals.ml.MeshNeuralNetworkProcessor", () -> {
            MeshNeuralNetworkProcessor model = new MeshNeuralNetworkProcessor(1, 0.5, 0.5, 0, FeatureActivation.RELU,
                    new double[][] {{1}, {-1}}, new double[] {0, 0});
            return results(DirectGraphNetwork.model(model.propagate(mesh())),
                    DirectGraphNetwork.model(model.propagateSteps(mesh(), 2)),
                    model.vertexNormals(mesh()), model.meshEmbedding(mesh()), model.logits(mesh()),
                            model.probabilities(mesh()),
                    model.predict(mesh()), model.accuracy(List.of(mesh()), new int[] {0}), null,
                    model.fit(List.of(mesh()), new int[] {1}, 50, 0.1).predict(mesh()));
        });
        calls.put("com.merlab.signals.ml.MeshNeuralNetworkProcessor random",
                () -> results(MeshNeuralNetworkProcessor.randomModel(1, 2, 7, 0.5, 1, 0.5, 0.5, 0,
                FeatureActivation.RELU).predict(mesh())));
    }

    /** The graph of E23: 3 nodes with 2 values each; edges from 0 to 1 and from 1 to 2. */
    private static GraphDataSet graph() {
        return new GraphDataSet(3, List.of(signal(1, 0), signal(0, 1), signal(1, 1)),
                List.of(new GraphDataSet.Edge(0, 1), new GraphDataSet.Edge(1, 2)));
    }

    /** 4 corners of a tetrahedron and 2 of its triangles. */
    private static MeshDataSet mesh() {
        return new MeshDataSet(List.of(signal(0, 0, 0), signal(1, 0, 0), signal(0, 1, 0), signal(0, 0, 1)),
                List.of(signal(1), signal(0), signal(0), signal(1)),
                List.of(new MeshDataSet.Triangle(0, 1, 2), new MeshDataSet.Triangle(0, 1, 3)));
    }

    /** A map with edges as keys, the way the REST writes it: a list sorted by key. */
    private static List<Object> edges(Map<GraphDataSet.Edge, Double> weights) {
        return weights.entrySet().stream().sorted(Comparator.comparing(one -> one.getKey().toString()))
                .<Object>map(one -> Map.of("key", one.getKey(), "value", one.getValue())).toList();
    }

    /** A state with a graph and the new places of its nodes. */
    private static Object moved(Record state) {
        return withGraph(state, "coordinates");
    }

    /** A state with a graph and an arrow for each node. */
    private static Object field(Record state) {
        return withGraph(state, "vectorFields");
    }

    private static Object withGraph(Record state, String other) {
        try {
            return Map.of("graph", DirectGraphNetwork.model(state.getClass().getMethod("graph").invoke(state)),
                    other, state.getClass().getMethod(other).invoke(state));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
