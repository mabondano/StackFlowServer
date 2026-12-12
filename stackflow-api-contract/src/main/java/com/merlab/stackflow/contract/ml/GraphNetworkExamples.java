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
 * The requests of {@link AlgorithmExamples} for complete graph networks (E24). The graph of E23 in every example:
 * 3 nodes with 2 values each, and edges from 0 to 1 and from 1 to 2; the targets of training are 0.5, 1 and 1.5.
 */
final class GraphNetworkExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E24.1
            new Example(ML + "GraphConvolutionalNetworkProcessor",
                    "layers of averages over the neighbours; train learns the targets 0.5, 1 and 1.5", """
                    {"params":{"layers":[{"weight":1,"bias":0,"activation":"IDENTITY"}]},
                     "actions":[
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"train","trainerParams":{"epochs":200,"learningRate":0.1},
                         "data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,
                           "target":1},{"source":1,"target":2}]},"targets":[[0.5,0.5],[1,1],[1.5,1.5]]}},
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphConvolutionalNetworkTrainer",
                    "the trainer alone: it returns the trained network, its loss and its epochs", """
                    {"params":{"epochs":200,"learningRate":0.1},
                     "actions":[
                       {"name":"train","data":{"model":{"layers":[{"weight":1,"bias":0,"activation":"IDENTITY"}]},
                         "graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,"target":1},
                         {"source":1,"target":2}]},"targets":[[0.5,0.5],[1,1],[1.5,1.5]]}}],
                     "mode":"sync"}"""),
            // E24.2
            new Example(ML + "GraphSAGENetworkProcessor classes",
                    "its own values next to those of its neighbours; it learns the targets almost exactly", """
                    {"params":{"layers":[{"projection":[[1,0,0.5,0],[0,1,0,0.5]],"bias":[0,0],"activation":"IDENTITY"}]},
                     "actions":[
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"train","trainerParams":{"epochs":200,"learningRate":0.1},
                         "data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,
                           "target":1},{"source":1,"target":2}]},"targets":[[0.5,0.5],[1,1],[1.5,1.5]]}},
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphSAGENetworkTrainer",
                    "the trainer alone", """
                    {"params":{"epochs":200,"learningRate":0.1},
                     "actions":[
                       {"name":"train","data":{"model":{"layers":[{"projection":[[1,0,0.5,0],[0,1,0,0.5]],"bias":[0,0],
                         "activation":"IDENTITY"}]},"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"targets":[[0.5,0.5],[1,1],[1.5,1.5]]}}],
                     "mode":"sync"}"""),
            // E24.3
            new Example(ML + "GraphAttentionNetworkProcessor",
                    "attention layers; train changes how each node weighs its neighbours", """
                    {"params":{"layers":[{"temperature":1}]},
                     "actions":[
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"train","trainerParams":{"epochs":200,"learningRate":0.1},
                         "data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,
                           "target":1},{"source":1,"target":2}]},"targets":[[0.5,0.5],[1,1],[1.5,1.5]]}},
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphAttentionNetworkTrainer",
                    "the trainer alone", """
                    {"params":{"epochs":200,"learningRate":0.1},
                     "actions":[
                       {"name":"train","data":{"model":{"layers":[{"temperature":1}]},"graph":{"nodeCount":3,
                         "nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,"target":1},{"source":1,"target":2}]},
                         "targets":[[0.5,0.5],[1,1],[1.5,1.5]]}}],
                     "mode":"sync"}"""),
            // E24.4
            new Example(ML + "GraphIsomorphismNetworkProcessor",
                    "layers that add each node and its neighbours, then project", """
                    {"params":{"layers":[{"epsilon":0,"projection":[[1,0],[0,1]],"bias":[0,0],"activation":"IDENTITY"}]},
                     "actions":[
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"train","trainerParams":{"epochs":200,"learningRate":0.05},
                         "data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,
                           "target":1},{"source":1,"target":2}]},"targets":[[0.5,0.5],[1,1],[1.5,1.5]]}},
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphIsomorphismNetworkTrainer",
                    "the trainer alone", """
                    {"params":{"epochs":200,"learningRate":0.05},
                     "actions":[
                       {"name":"train","data":{"model":{"layers":[{"epsilon":0,"projection":[[1,0],[0,1]],"bias":[0,0],
                         "activation":"IDENTITY"}]},"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"targets":[[0.5,0.5],[1,1],[1.5,1.5]]}}],
                     "mode":"sync"}"""),
            // E24.5
            new Example(ML + "GraphFeatureAutoencoderProcessor",
                    "each node and its neighbours squeezed into 1 number and back; train improves it", """
                    {"params":{"encoderProjection":[[0.25,0.25,0.25,0.25]],"encoderBias":[0],"decoderProjection":[[1],
                      [1]],"decoderBias":[0,0],"encoderActivation":"IDENTITY"},
                     "actions":[
                       {"name":"reconstruct","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"train","trainerParams":{"epochs":300,"learningRate":0.1},
                         "data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,
                           "target":1},{"source":1,"target":2}]}}},
                       {"name":"reconstruct","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphFeatureAutoencoderTrainer",
                    "the trainer alone", """
                    {"params":{"epochs":300,"learningRate":0.1},
                     "actions":[
                       {"name":"train","data":{"model":{"encoderProjection":[[0.25,0.25,0.25,0.25]],"encoderBias":[0],
                         "decoderProjection":[[1],[1]],"decoderBias":[0,0],"encoderActivation":"IDENTITY"},
                         "graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,"target":1},
                         {"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            // E24.6
            new Example(ML + "GraphVariationalAutoencoderProcessor",
                    "the same with a random code; with noise 0 the result is repeatable", """
                    {"params":{"meanProjection":[[0.25,0.25,0.25,0.25]],"meanBias":[0],
                      "logVarianceProjection":[[0,0,0,0]],"logVarianceBias":[-4],"decoderProjection":[[1],[1]],
                      "decoderBias":[0,0]},
                     "actions":[
                       {"name":"reconstruct","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"noise":[[0],[0],[0]]}},
                       {"name":"evaluate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"noise":[[0],[0],[0]],"beta":1}},
                       {"name":"train","trainerParams":{"epochs":300,"learningRate":0.05,"beta":0.1,"seed":7},
                         "data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,
                           "target":1},{"source":1,"target":2}]}}},
                       {"name":"evaluate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"noise":[[0],[0],[0]],"beta":1}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphVariationalAutoencoderTrainer",
                    "the trainer alone; beta weighs how tidy the code must be", """
                    {"params":{"epochs":300,"learningRate":0.05,"beta":0.1,"seed":7},
                     "actions":[
                       {"name":"train","data":{"model":{"meanProjection":[[0.25,0.25,0.25,0.25]],"meanBias":[0],
                         "logVarianceProjection":[[0,0,0,0]],"logVarianceBias":[-4],"decoderProjection":[[1],[1]],
                         "decoderBias":[0,0]},"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            // E24.7
            new Example(ML + "GraphTransformerProcessor",
                    "attention between neighbours with queries, keys and values; train learns the targets", """
                    {"params":{"queryProjection":[[1,0],[0,1]],"keyProjection":[[1,0],[0,1]],"valueProjection":[[1,0],
                      [0,1]],"temperature":1,"activation":"IDENTITY"},
                     "actions":[
                       {"name":"propagate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"train","trainerParams":{"epochs":200,"learningRate":0.1},
                         "data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,
                           "target":1},{"source":1,"target":2}]},"targets":[[0.5,0.5],[1,1],[1.5,1.5]]}},
                       {"name":"propagate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphTransformerTrainer",
                    "the trainer alone", """
                    {"params":{"epochs":200,"learningRate":0.1},
                     "actions":[
                       {"name":"train","data":{"model":{"queryProjection":[[1,0],[0,1]],"keyProjection":[[1,0],[0,1]],
                         "valueProjection":[[1,0],[0,1]],"temperature":1,"activation":"IDENTITY"},
                         "graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,"target":1},
                         {"source":1,"target":2}]},"targets":[[0.5,0.5],[1,1],[1.5,1.5]]}}],
                     "mode":"sync"}"""),
            // E24.8
            new Example(ML + "GraphFoundationProcessor",
                    "one signal per graph; it learns to give 1 1 to one graph and 0 0 to the other", """
                    {"params":{"layers":[{"queryProjection":[[1,0],[0,1]],"keyProjection":[[1,0],[0,1]],
                      "valueProjection":[[1,0],[0,1]],"temperature":1,"activation":"IDENTITY"}]},
                     "actions":[
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"train","trainerParams":{"epochs":200,"learningRate":0.1},
                         "data":{"graphs":[{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,
                           "target":1},{"source":1,"target":2}]},{"nodeCount":3,"nodeFeatures":[[0.9,0.1],[0.1,0.9],
                           [0.9,0.9]],"edges":[{"source":0,"target":1},{"source":1,"target":2}]}],"targets":[[1,1],[0,0]]}},
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[0.9,0.1],[0.1,0.9],[0.9,0.9]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphFoundationTrainer",
                    "the trainer alone", """
                    {"params":{"epochs":200,"learningRate":0.1},
                     "actions":[
                       {"name":"train","data":{"model":{"layers":[{"queryProjection":[[1,0],[0,1]],
                         "keyProjection":[[1,0],[0,1]],"valueProjection":[[1,0],[0,1]],"temperature":1,
                         "activation":"IDENTITY"}]},"graphs":[{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},{"nodeCount":3,
                         "nodeFeatures":[[0.9,0.1],[0.1,0.9],[0.9,0.9]],"edges":[{"source":0,"target":1},{"source":1,
                         "target":2}]}],"targets":[[1,1],[0,0]]}}],
                     "mode":"sync"}"""),
            // E24.9
            new Example(ML + "GatedGraphNeuralNetworkProcessor",
                    "gates like a GRU decide how much of each message to keep; encodeSteps shows each round", """
                    {"params":{"steps":2,"resetSelfWeight":0.5,"resetMessageWeight":0.5,"resetBias":0,
                      "updateSelfWeight":0.5,"updateMessageWeight":0.5,"updateBias":0,"candidateSelfWeight":1,
                      "candidateMessageWeight":1,"candidateBias":0},
                     "actions":[
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"encodeSteps","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GatedGraphNeuralNetworkProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"steps":2,"seed":7,"scale":0.5},
                     "actions":[
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            // E24.10
            new Example(ML + "RelationalGraphConvolutionProcessor",
                    "each kind of edge has its own weight: a friend adds, a rival subtracts", """
                    {"params":{"relationWeights":{"friend":1,"rival":-1},"selfWeight":1,"bias":0,"activation":"IDENTITY"},
                     "actions":[
                       {"name":"propagate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"edges":[{"source":0,"target":1,
                         "relation":"friend"},{"source":1,"target":2,"relation":"rival"}]}},
                       {"name":"propagateSteps","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"edges":[{"source":0,"target":1,
                         "relation":"friend"}],"steps":2}},
                       {"name":"relationWeight","data":{"relation":"rival"}}],
                     "mode":"sync"}"""),
            new Example(ML + "RelationalGraphConvolutionProcessor random",
                    "the same with the weights of the relations at random", """
                    {"create":"randomModel",
                     "params":{"relations":["friend","rival"],"selfWeight":1,"bias":0,"activation":"IDENTITY","seed":7,
                       "scale":0.5},
                     "actions":[
                       {"name":"relationWeight","data":{"relation":"rival"}}],
                     "mode":"sync"}"""),
            new Example(ML + "HeterogeneousGraphNeuralNetworkProcessor",
                    "nodes of different kinds: a user (node 0) buys an item (node 1)", """
                    {"params":{"nodeTypeWeights":{"user":1,"item":0.5},"relationWeights":{"buys":1},"bias":0},
                     "actions":[
                       {"name":"propagate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"nodeTypes":["user","item","item"],
                         "typedEdges":[{"source":0,"target":1,"relation":"buys"}]}},
                       {"name":"propagateSteps","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"nodeTypes":["user","item","item"],
                         "typedEdges":[{"source":0,"target":1,"relation":"buys"}],"steps":2}},
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"nodeTypes":["user","item","item"],
                         "typedEdges":[{"source":0,"target":1,"relation":"buys"}]}}],
                     "mode":"sync"}"""),
            new Example(ML + "HeterogeneousGraphNeuralNetworkProcessor tanh",
                    "the same with a tanh activation", """
                    {"params":{"nodeTypeWeights":{"user":1,"item":0.5},"relationWeights":{"buys":1},"bias":0,
                      "activation":"tanh"},
                     "actions":[
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"nodeTypes":["user","item","item"],
                         "typedEdges":[{"source":0,"target":1,"relation":"buys"}]}}],
                     "mode":"sync"}"""),
            new Example(ML + "HeterogeneousGraphNeuralNetworkProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"nodeTypes":["user","item"],"relations":["buys"],"seed":7,"scale":0.5},
                     "actions":[
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"nodeTypes":["user","item","item"],
                         "typedEdges":[{"source":0,"target":1,"relation":"buys"}]}}],
                     "mode":"sync"}"""),
            // E24.11
            new Example(ML + "TemporalGraphNeuralNetworkProcessor",
                    "the same graph at two moments; each node mixes what it was with what it is now", """
                    {"params":{"spatialLayer":{"selfWeight":1,"neighborWeight":0.5,"bias":0,"activation":"IDENTITY"},
                      "previousStateWeight":0.5,"currentStateWeight":0.5,"bias":0,"activation":"IDENTITY"},
                     "actions":[
                       {"name":"encodeLast","data":{"snapshots":[{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},{"nodeCount":3,
                         "nodeFeatures":[[0.9,0.1],[0.1,0.9],[0.9,0.9]],"edges":[{"source":0,"target":1},{"source":1,
                         "target":2}]}]}},
                       {"name":"encodeTrajectory","data":{"snapshots":[{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],
                         [1,1]],"edges":[{"source":0,"target":1},{"source":1,"target":2}]},{"nodeCount":3,
                         "nodeFeatures":[[0.9,0.1],[0.1,0.9],[0.9,0.9]],"edges":[{"source":0,"target":1},{"source":1,
                         "target":2}]}]}},
                       {"name":"graphEmbedding","data":{"snapshots":[{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},{"nodeCount":3,
                         "nodeFeatures":[[0.9,0.1],[0.1,0.9],[0.9,0.9]],"edges":[{"source":0,"target":1},{"source":1,
                         "target":2}]}]}},
                       {"name":"timeSteps","data":{"snapshots":[{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},{"nodeCount":3,
                         "nodeFeatures":[[0.9,0.1],[0.1,0.9],[0.9,0.9]],"edges":[{"source":0,"target":1},{"source":1,
                         "target":2}]}]}}],
                     "mode":"sync"}"""),
            new Example(ML + "TemporalGraphNeuralNetworkProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"seed":7,"scale":0.5},
                     "actions":[
                       {"name":"graphEmbedding","data":{"snapshots":[{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},{"nodeCount":3,
                         "nodeFeatures":[[0.9,0.1],[0.1,0.9],[0.9,0.9]],"edges":[{"source":0,"target":1},{"source":1,
                         "target":2}]}]}}],
                     "mode":"sync"}"""),
            // E24.12
            new Example(ML + "GraphNeuralODEProcessor",
                    "the values of the nodes change in time like an equation; it learns to reach 0.9 and 0.1", """
                    {"params":{"stepSize":0.1,"steps":1,"selfDynamicsWeight":-1,"neighborDynamicsWeight":0.5,"bias":0},
                     "actions":[
                       {"name":"integrate","data":{"initialGraph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"finalGraph","data":{"initialGraph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"graphEmbedding","data":{"initialGraph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],
                         [1,1]],"edges":[{"source":0,"target":1},{"source":1,"target":2}]}}},
                       {"name":"train","trainerParams":{"epochs":50,"learningRate":0.1},
                         "data":{"samples":[{"initialGraph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                           "edges":[{"source":0,"target":1},{"source":1,"target":2}]},
                           "targetTrajectory":[{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,
                           "target":1},{"source":1,"target":2}]},{"nodeCount":3,"nodeFeatures":[[0.9,0.1],[0.1,0.9],
                           [0.9,0.9]],"edges":[{"source":0,"target":1},{"source":1,"target":2}]}]}]}},
                       {"name":"finalGraph","data":{"initialGraph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphNeuralODEProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"stepSize":0.1,"steps":1,"seed":7,"scale":0.5},
                     "actions":[
                       {"name":"graphEmbedding","data":{"initialGraph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],
                         [1,1]],"edges":[{"source":0,"target":1},{"source":1,"target":2}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "GraphNeuralODETrainer",
                    "meanSquaredError measures a model; train improves it", """
                    {"params":{"epochs":50,"learningRate":0.1},
                     "actions":[
                       {"name":"meanSquaredError","data":{"model":{"stepSize":0.1,"steps":1,"selfDynamicsWeight":-1,
                         "neighborDynamicsWeight":0.5,"bias":0},"samples":[{"initialGraph":{"nodeCount":3,
                         "nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,"target":1},{"source":1,"target":2}]},
                         "targetTrajectory":[{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,
                         "target":1},{"source":1,"target":2}]},{"nodeCount":3,"nodeFeatures":[[0.9,0.1],[0.1,0.9],
                         [0.9,0.9]],"edges":[{"source":0,"target":1},{"source":1,"target":2}]}]}]}},
                       {"name":"train","data":{"initial":{"stepSize":0.1,"steps":1,"selfDynamicsWeight":-1,
                         "neighborDynamicsWeight":0.5,"bias":0},"samples":[{"initialGraph":{"nodeCount":3,
                         "nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,"target":1},{"source":1,"target":2}]},
                         "targetTrajectory":[{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],"edges":[{"source":0,
                         "target":1},{"source":1,"target":2}]},{"nodeCount":3,"nodeFeatures":[[0.9,0.1],[0.1,0.9],
                         [0.9,0.9]],"edges":[{"source":0,"target":1},{"source":1,"target":2}]}]}]}}],
                     "mode":"sync"}"""),
            // E24.13
            new Example(ML + "MultimodalGraphNeuralNetworkProcessor",
                    "each node has a second kind of data; both are fused before passing messages", """
                    {"params":{"fusion":{"firstScale":1,"secondScale":1,"fusionBias":0,"temperature":1},
                      "messagePassing":{"selfWeight":1,"neighborWeight":0.5,"bias":0,"activation":"IDENTITY"},"rounds":1},
                     "actions":[
                       {"name":"encode","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"secondModality":[[1,1],[0,0],[1,0]]}},
                       {"name":"embed","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"secondModality":[[1,1],[0,0],[1,0]]}}],
                     "mode":"sync"}""")
    );

    private GraphNetworkExamples() {
    }
}
