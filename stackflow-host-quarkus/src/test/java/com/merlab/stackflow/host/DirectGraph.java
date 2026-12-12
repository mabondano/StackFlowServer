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

import com.merlab.signals.ml.GraphAttentionProcessor;
import com.merlab.signals.ml.GraphConvolutionProcessor;
import com.merlab.signals.ml.GraphDataSet;
import com.merlab.signals.ml.GraphEdgeScoreProcessor;
import com.merlab.signals.ml.GraphEdgeThresholdProcessor;
import com.merlab.signals.ml.GraphIsomorphismProcessor;
import com.merlab.signals.ml.GraphMeanPoolingProcessor;
import com.merlab.signals.ml.GraphNeuralNetworkProcessor;
import com.merlab.signals.ml.GraphPoolingProcessor;
import com.merlab.signals.ml.GraphSAGEProcessor;
import com.merlab.signals.ml.MessagePassingProcessor;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with graphs (E23). */
final class DirectGraph {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.MessagePassingProcessor",
            "com.merlab.signals.ml.GraphNeuralNetworkProcessor",
            "com.merlab.signals.ml.GraphConvolutionProcessor",
            "com.merlab.signals.ml.GraphSAGEProcessor",
            "com.merlab.signals.ml.GraphAttentionProcessor",
            "com.merlab.signals.ml.GraphIsomorphismProcessor",
            "com.merlab.signals.ml.GraphMeanPoolingProcessor",
            "com.merlab.signals.ml.GraphPoolingProcessor",
            "com.merlab.signals.ml.GraphEdgeScoreProcessor",
            "com.merlab.signals.ml.GraphEdgeThresholdProcessor");

    private DirectGraph() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E23.1
        // E23.2
        calls.put("com.merlab.signals.ml.MessagePassingProcessor", () -> results(new MessagePassingProcessor(1, 0.5, 0,
                MessagePassingProcessor.Activation.IDENTITY).propagate(graph())));
        calls.put("com.merlab.signals.ml.GraphNeuralNetworkProcessor",
                () -> results(new GraphNeuralNetworkProcessor(List.of(new MessagePassingProcessor(1, 0.5, 0,
                MessagePassingProcessor.Activation.IDENTITY), new MessagePassingProcessor(1, 0.5, 0,
                MessagePassingProcessor.Activation.RELU))).encode(graph())));
        // E23.3
        calls.put("com.merlab.signals.ml.GraphConvolutionProcessor", () -> results(new GraphConvolutionProcessor(1, 0,
                GraphConvolutionProcessor.Activation.IDENTITY).propagate(graph())));
        calls.put("com.merlab.signals.ml.GraphSAGEProcessor", () -> results(new GraphSAGEProcessor(new double[][] {{1,
                0, 0.5, 0}, {0, 1, 0, 0.5}}, new double[] {0, 0},
                GraphSAGEProcessor.Activation.IDENTITY).propagate(graph())));
        // E23.4
        calls.put("com.merlab.signals.ml.GraphAttentionProcessor",
                () -> results(new GraphAttentionProcessor(1).propagate(graph())));
        calls.put("com.merlab.signals.ml.GraphIsomorphismProcessor", () -> results(new GraphIsomorphismProcessor(0,
                new double[][] {{1, 0}, {0, 1}}, new double[] {0, 0},
                GraphIsomorphismProcessor.Activation.IDENTITY).propagate(graph())));
        // E23.5
        calls.put("com.merlab.signals.ml.GraphMeanPoolingProcessor",
                () -> results(new GraphMeanPoolingProcessor().pool(graph())));
        calls.put("com.merlab.signals.ml.GraphPoolingProcessor", () -> results(new GraphPoolingProcessor().pool(graph(),
                GraphPoolingProcessor.Mode.SUM),
                new GraphPoolingProcessor().pool(graph(), GraphPoolingProcessor.Mode.MAX)));
        // E23.6
        calls.put("com.merlab.signals.ml.GraphEdgeScoreProcessor",
                () -> results((Object) new GraphEdgeScoreProcessor().score(graph(),
                List.of(signal(1, 0), signal(0, 1), signal(1, 1)))));
        calls.put("com.merlab.signals.ml.GraphEdgeThresholdProcessor",
                () -> results(new GraphEdgeThresholdProcessor().generate(3, new double[][] {{0, 0.2, 0.9}, {0.2, 0,
                0.6}, {0.9, 0.6, 0}}, 0.5)));
    }

    /** 3 nodes with 2 values each; edges from 0 to 1 and from 1 to 2. */
    private static GraphDataSet graph() {
        return new GraphDataSet(3, List.of(signal(1, 0), signal(0, 1), signal(1, 1)),
                List.of(new GraphDataSet.Edge(0, 1), new GraphDataSet.Edge(1, 2)));
    }
}
