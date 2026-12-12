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
                     "mode":"sync"}""")
    );

    private GeometryExamples() {
    }
}
