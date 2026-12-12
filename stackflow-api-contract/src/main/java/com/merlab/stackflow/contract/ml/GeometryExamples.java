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

/** The requests of {@link AlgorithmExamples} for geometry, point clouds and meshes (E25). */
final class GeometryExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E25.1
            new Example(ML + "PointNetProcessor",
                    "a point cloud is a list of points; class 0 is spread along x, class 1 along y", """
                    {"params":{"featureWeights":[[1,0],[0,1]],"featureBias":[0,0],"classifierWeights":[[1,-1],[-1,1]],
                      "classifierBias":[0,0],"activation":"RELU"},
                     "actions":[
                       {"name":"pointFeatures","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}},
                       {"name":"globalFeatures","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}},
                       {"name":"logits","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}},
                       {"name":"probabilities","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}},
                       {"name":"predict","data":{"pointCloud":[[0,0],[0,1],[0.2,0]]}},
                       {"name":"accuracy","data":{"pointClouds":[[[0,0],[1,0],[0,0.2]],[[0,0],[0,1],[0.2,0]]],
                         "labels":[0,1]}},
                       {"name":"fit","data":{"pointClouds":[[[0,0],[1,0],[0,0.2]],[[0,0],[0,1],[0.2,0]]],"labels":[0,1],
                         "epochs":100,"learningRate":0.1}},
                       {"name":"predict","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}}],
                     "mode":"sync"}"""),
            new Example(ML + "PointNetProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"inputDimension":2,"featureDimension":3,"classCount":2,"seed":7,"scale":0.5,
                       "activation":"RELU"},
                     "actions":[
                       {"name":"predict","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}}],
                     "mode":"sync"}"""),
            // E25.2
            new Example(ML + "PointNetPlusPlusProcessor",
                    "PointNet on small regions around 2 centre points; each region adds its size as a value", """
                    {"params":{"pointDimension":2,"centroidCount":2,"neighborCount":2,
                      "regionClassifier":{"featureWeights":[[1,0,0],[0,1,0]],"featureBias":[0,0],
                      "classifierWeights":[[1,-1],[-1,1]],"classifierBias":[0,0],"activation":"RELU"}},
                     "actions":[
                       {"name":"localRegions","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}},
                       {"name":"abstractPointCloud","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}},
                       {"name":"globalFeatures","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}},
                       {"name":"probabilities","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}},
                       {"name":"predict","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}},
                       {"name":"accuracy","data":{"pointClouds":[[[0,0],[1,0],[0,0.2]],[[0,0],[0,1],[0.2,0]]],
                         "labels":[0,1]}},
                       {"name":"fit","data":{"pointClouds":[[[0,0],[1,0],[0,0.2]],[[0,0],[0,1],[0.2,0]]],"labels":[0,1],
                         "epochs":100,"learningRate":0.1}},
                       {"name":"accuracy","data":{"pointClouds":[[[0,0],[1,0],[0,0.2]],[[0,0],[0,1],[0.2,0]]],
                         "labels":[0,1]}}],
                     "mode":"sync"}"""),
            new Example(ML + "PointNetPlusPlusProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"pointDimension":2,"centroidCount":2,"neighborCount":2,"featureDimension":3,
                       "classCount":2,"seed":7,"scale":0.5,"activation":"RELU"},
                     "actions":[
                       {"name":"predict","data":{"pointCloud":[[0,0],[1,0],[0,0.2]]}}],
                     "mode":"sync"}"""),
            // E25.3
            new Example(ML + "GeometricDeepLearningProcessor",
                    "a graph whose nodes have a place in space: near neighbours weigh more", """
                    {"params":{"selfWeight":1,"neighborWeight":0.5,"distanceScale":1,"bias":0},
                     "actions":[
                       {"name":"propagate","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}},
                       {"name":"propagateSteps","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]],"steps":2}},
                       {"name":"geometricEdgeWeights","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}},
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}},
                       {"name":"distance","data":{"first":[0,0,0],"second":[3,4,0]}}],
                     "mode":"sync"}"""),
            new Example(ML + "GeometricDeepLearningProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"seed":7,"scale":0.5,"distanceScale":1},
                     "actions":[
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}}],
                     "mode":"sync"}"""),
            new Example(ML + "EquivariantNeuralNetworkProcessor",
                    "moving or turning the points moves the result the same way; the points move too", """
                    {"params":{"selfWeight":1,"neighborWeight":0.5,"coordinateWeight":0.1,"distanceScale":1,"bias":0},
                     "actions":[
                       {"name":"forward","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}},
                       {"name":"forwardSteps","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]],"steps":2}},
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}},
                       {"name":"radialWeight","data":{"first":[0,0,0],"second":[1,0,0]}}],
                     "mode":"sync"}"""),
            new Example(ML + "EquivariantNeuralNetworkProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"seed":7,"scale":0.5,"distanceScale":1},
                     "actions":[
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}}],
                     "mode":"sync"}"""),
            // E25.4
            new Example(ML + "EGNNProcessor",
                    "the same, and a gate says how much each edge counts", """
                    {"params":{"selfWeight":1,"neighborWeight":0.5,"featureDeltaWeight":0.5,"coordinateWeight":0.1,
                      "distanceScale":1,"bias":0},
                     "actions":[
                       {"name":"forward","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}},
                       {"name":"forwardSteps","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]],"steps":2}},
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}},
                       {"name":"edgeGate","data":{"sourceFeature":[1,0],"targetFeature":[0,1],
                         "sourceCoordinate":[0,0,0],"targetCoordinate":[1,0,0]}}],
                     "mode":"sync"}"""),
            new Example(ML + "EGNNProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"seed":7,"scale":0.5,"distanceScale":1},
                     "actions":[
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}}],
                     "mode":"sync"}"""),
            // E25.5
            new Example(ML + "SE3TransformerProcessor",
                    "attention between neighbours that respects turns in space", """
                    {"params":{"queryWeight":1,"keyWeight":1,"valueWeight":1,"coordinateWeight":0.1,
                      "distanceBiasWeight":0.5,"bias":0},
                     "actions":[
                       {"name":"forward","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}},
                       {"name":"forwardSteps","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]],"steps":2}},
                       {"name":"attentionWeights","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]],"node":1}},
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}}],
                     "mode":"sync"}"""),
            new Example(ML + "SE3TransformerProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"seed":7,"scale":0.5},
                     "actions":[
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}}],
                     "mode":"sync"}"""),
            // E25.6
            new Example(ML + "TensorFieldNetworkProcessor",
                    "each node gets an arrow in space; tensorNorms gives the length of each arrow", """
                    {"params":{"selfWeight":1,"neighborWeight":0.5,"vectorWeight":0.5,"distanceScale":1,"bias":0},
                     "actions":[
                       {"name":"forward","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}},
                       {"name":"forwardSteps","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]],"steps":2}},
                       {"name":"radialEdgeWeights","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}},
                       {"name":"tensorNorms","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}},
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}}],
                     "mode":"sync"}"""),
            new Example(ML + "TensorFieldNetworkProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"seed":7,"scale":0.5,"distanceScale":1},
                     "actions":[
                       {"name":"graphEmbedding","data":{"graph":{"nodeCount":3,"nodeFeatures":[[1,0],[0,1],[1,1]],
                         "edges":[{"source":0,"target":1},{"source":1,"target":2}]},"coordinates":[[0,0,0],[1,0,0],
                         [0,1,0]]}}],
                     "mode":"sync"}"""),
            // E25.7
            new Example(ML + "MeshNeuralNetworkProcessor",
                    "4 corners, 2 triangles; each corner mixes its value with its neighbours and its normal", """
                    {"params":{"selfWeight":1,"neighborWeight":0.5,"normalWeight":0.5,"bias":0,"activation":"RELU",
                      "classifierWeights":[[1],[-1]],"classifierBias":[0,0]},
                     "actions":[
                       {"name":"propagate","data":{"mesh":{"vertices":[[0,0,0],[1,0,0],[0,1,0],[0,0,1]],
                         "vertexFeatures":[[1],[0],[0],[1]],"faces":[{"a":0,"b":1,"c":2},{"a":0,"b":1,"c":3}]}}},
                       {"name":"propagateSteps","data":{"mesh":{"vertices":[[0,0,0],[1,0,0],[0,1,0],[0,0,1]],
                         "vertexFeatures":[[1],[0],[0],[1]],"faces":[{"a":0,"b":1,"c":2},{"a":0,"b":1,"c":3}]},"steps":2}},
                       {"name":"vertexNormals","data":{"mesh":{"vertices":[[0,0,0],[1,0,0],[0,1,0],[0,0,1]],
                         "vertexFeatures":[[1],[0],[0],[1]],"faces":[{"a":0,"b":1,"c":2},{"a":0,"b":1,"c":3}]}}},
                       {"name":"meshEmbedding","data":{"mesh":{"vertices":[[0,0,0],[1,0,0],[0,1,0],[0,0,1]],
                         "vertexFeatures":[[1],[0],[0],[1]],"faces":[{"a":0,"b":1,"c":2},{"a":0,"b":1,"c":3}]}}},
                       {"name":"logits","data":{"mesh":{"vertices":[[0,0,0],[1,0,0],[0,1,0],[0,0,1]],
                         "vertexFeatures":[[1],[0],[0],[1]],"faces":[{"a":0,"b":1,"c":2},{"a":0,"b":1,"c":3}]}}},
                       {"name":"probabilities","data":{"mesh":{"vertices":[[0,0,0],[1,0,0],[0,1,0],[0,0,1]],
                         "vertexFeatures":[[1],[0],[0],[1]],"faces":[{"a":0,"b":1,"c":2},{"a":0,"b":1,"c":3}]}}},
                       {"name":"predict","data":{"mesh":{"vertices":[[0,0,0],[1,0,0],[0,1,0],[0,0,1]],
                         "vertexFeatures":[[1],[0],[0],[1]],"faces":[{"a":0,"b":1,"c":2},{"a":0,"b":1,"c":3}]}}},
                       {"name":"accuracy","data":{"meshes":[{"vertices":[[0,0,0],[1,0,0],[0,1,0],[0,0,1]],
                         "vertexFeatures":[[1],[0],[0],[1]],"faces":[{"a":0,"b":1,"c":2},{"a":0,"b":1,"c":3}]}],
                         "labels":[0]}},
                       {"name":"fit","data":{"meshes":[{"vertices":[[0,0,0],[1,0,0],[0,1,0],[0,0,1]],
                         "vertexFeatures":[[1],[0],[0],[1]],"faces":[{"a":0,"b":1,"c":2},{"a":0,"b":1,"c":3}]}],
                         "labels":[1],"epochs":50,"learningRate":0.1}},
                       {"name":"predict","data":{"mesh":{"vertices":[[0,0,0],[1,0,0],[0,1,0],[0,0,1]],
                         "vertexFeatures":[[1],[0],[0],[1]],"faces":[{"a":0,"b":1,"c":2},{"a":0,"b":1,"c":3}]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "MeshNeuralNetworkProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"featureWidth":1,"classCount":2,"seed":7,"scale":0.5,"selfWeight":1,"neighborWeight":0.5,
                       "normalWeight":0.5,"bias":0,"activation":"RELU"},
                     "actions":[
                       {"name":"predict","data":{"mesh":{"vertices":[[0,0,0],[1,0,0],[0,1,0],[0,0,1]],
                         "vertexFeatures":[[1],[0],[0],[1]],"faces":[{"a":0,"b":1,"c":2},{"a":0,"b":1,"c":3}]}}}],
                     "mode":"sync"}""")
    );

    private GeometryExamples() {
    }
}
