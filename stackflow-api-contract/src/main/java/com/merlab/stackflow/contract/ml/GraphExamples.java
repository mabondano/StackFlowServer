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
package com.merlab.stackflow.contract.ml;

import com.merlab.stackflow.contract.ml.AlgorithmExamples.Example;
import java.util.List;

/**
 * The requests of {@link AlgorithmExamples} for graphs (E23). The same graph in every example: 3 nodes with 2 values each,
 * and two edges, 0 to 1 and 1 to 2 (a node's neighbours are the nodes its edges point to).
 */
final class GraphExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E23.1
            // E23.2
            new Example(ML + "MessagePassingProcessor",
                    "each node keeps its values and adds half of the node its edge points to", """
                    {"params":{"selfWeight":1,"neighborWeight":0.5,"bias":0,"activation":"IDENTITY"},
                     "actions":[
                       {"name":"propagate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphNeuralNetworkProcessor",
                    "two message passing layers, one after the other", """
                    {"params":{"layers":[{"selfWeight":1,"neighborWeight":0.5,"bias":0,"activation":"IDENTITY"},
                       {"selfWeight":1,"neighborWeight":0.5,"bias":0,"activation":"RELU"}]},
                     "actions":[
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            // E23.3
            new Example(ML + "GraphConvolutionProcessor",
                    "each node becomes the average of itself and its neighbours", """
                    {"params":{"weight":1,"bias":0,"activation":"IDENTITY"},
                     "actions":[
                       {"name":"propagate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphSAGEProcessor",
                    "its own values and those of the neighbours side by side, then one projection", """
                    {"params":{"projection":[[1,0,0.5,0],[0,1,0,0.5]],"bias":[0,0],"activation":"IDENTITY"},
                     "actions":[
                       {"name":"propagate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            // E23.4
            new Example(ML + "GraphAttentionProcessor",
                    "each node weighs itself and its neighbours by how similar they are", """
                    {"params":{"temperature":1},
                     "actions":[
                       {"name":"propagate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphIsomorphismProcessor",
                    "the sum of itself and its neighbours, then a projection: it tells graphs apart well", """
                    {"params":{"epsilon":0,"projection":[[1,0],[0,1]],"bias":[0,0],"activation":"IDENTITY"},
                     "actions":[
                       {"name":"propagate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            // E23.5
            new Example(ML + "GraphMeanPoolingProcessor",
                    "the whole graph in one signal: the average of its nodes", """
                    {"params":{},
                     "actions":[
                       {"name":"pool","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphPoolingProcessor",
                    "the same with a sum or a maximum", """
                    {"params":{},
                     "actions":[
                       {"name":"pool","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"mode":"SUM"}},
                       {"name":"pool","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"mode":"MAX"}}],
                     "mode":"sync"}"""),
            // E23.6
            new Example(ML + "GraphEdgeScoreProcessor",
                    "how likely an edge is between each two nodes, from their values", """
                    {"params":{},
                     "actions":[
                       {"name":"score","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"embeddings":[[1,0],[0,1],[1,1]]}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphEdgeThresholdProcessor",
                    "edges for the scores above 0.5: node 2 joins 0 and 1", """
                    {"params":{},
                     "actions":[
                       {"name":"generate","data":{"nodeCount":3,"scores":[[0,0.2,0.9],[0.2,0,0.6],[0.9,0.6,0]],
                         "threshold":0.5}}],
                     "mode":"sync"}""")
    );

    private GraphExamples() {
    }
}
