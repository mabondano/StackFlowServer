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

/** The requests of {@link AlgorithmExamples} that find groups or make many columns fewer (E10). */
final class GroupExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E10.1
            new Example(ML + "KMediansProcessor2",
                    "two groups; targets are needed but not used; the middles are in the state", """
                    {"params":{"k":2,"maxIterations":50,"rnd":42,
                       "ds":{"inputs":[[1,2],[1.2,1.9],[8,9],[8.2,9.1],[1.1,2.2],[7.9,8.8]],
                         "targets":[[0],[0],[0],[0],[0],[0]]}},
                     "actions":[
                       {"name":"fit"}],
                     "mode":"sync"}"""),
            // E10.2
            new Example(ML + "HierarchicalClusteringProcessor",
                    "joins the nearest points until two groups are left; the state tells in which order", """
                    {"params":{"metric":"EUCLIDEAN",
                       "ds":{"inputs":[[1,2],[1.2,1.9],[8,9],[8.2,9.1],[1.1,2.2],[7.9,8.8]],
                         "targets":[[0],[0],[0],[0],[0],[0]]}},
                     "actions":[
                       {"name":"fit","data":{"targetClusters":2}}],
                     "mode":"sync"}"""),
            new Example(ML + "HierarchicalClusteringProcessor distance",
                    "the same with another distance (MINKOWSKI with p = 3), three groups", """
                    {"params":{"metric":"MINKOWSKI","metricParams":[3],
                       "ds":{"inputs":[[1,2],[1.2,1.9],[8,9],[8.2,9.1],[1.1,2.2],[7.9,8.8]],
                         "targets":[[0],[0],[0],[0],[0],[0]]}},
                     "actions":[
                       {"name":"fit","data":{"targetClusters":3}}],
                     "mode":"sync"}"""),
            // E10.3
            new Example(ML + "SOMProcessor2",
                    "a map of 2 x 2 cells learns where the points are; its weights are in the state", """
                    {"params":{"rows":2,"cols":2,"inputDim":2,"totalIterations":200,"initialLearningRate":0.5,"initialRadius":1,"seed":42},
                     "actions":[
                       {"name":"train","data":{"ds":{"inputs":[[1,2],[1.2,1.9],[8,9],[8.2,9.1],[1.1,2.2],[7.9,8.8]],
                         "targets":[[0],[0],[0],[0],[0],[0]]}}}],
                     "mode":"sync"}"""),
            // E10.4
            new Example(ML + "AdaptiveResonanceTheoryProcessor",
                    "it opens a new group when nothing known is similar enough: vigilance", """
                    {"params":{"inputWidth":4,"vigilance":0.6,"learningRate":1},
                     "actions":[
                       {"name":"learnAll","data":{"inputs":[[1,1,0,0],[1,1,0,0],[0,0,1,1]]}},
                       {"name":"learn","data":{"input":[0,1,1,1]}},
                       {"name":"predict","data":{"input":[1,0,0,0]}}],
                     "mode":"sync"}"""),
            // E10.5
            new Example(ML + "PcaTransformer", "height, weight and shoe size of five people become two numbers", """
                    {"params":{"components":2},
                     "actions":[
                       {"name":"fit","data":{"samples":[[170,70,42],[160,55,38],[180,85,44],[155,50,37],[175,78,43]]}},
                       {"name":"transform","data":{"sample":[165,60,40]}},
                       {"name":"fitTransform","data":{"samples":[[170,70,42],[160,55,38],[180,85,44],[155,50,37],[175,78,43]]}}],
                     "mode":"sync"}"""),
            new Example(ML + "Pca2DTransformer", "points with two numbers become one number", """
                    {"actions":[
                       {"name":"fit","data":{"samples":[[1,2],[1.2,1.9],[8,9],[8.2,9.1],[1.1,2.2],[7.9,8.8]]}},
                       {"name":"transform","data":{"sample":[5,5]}},
                       {"name":"fitTransform","data":{"samples":[[1,2],[1.2,1.9],[8,9],[8.2,9.1],[1.1,2.2],[7.9,8.8]]}}],
                     "mode":"sync"}"""),
            // E10.6
            new Example(ML + "TsneTransformer", "five people as points of a drawing; the ones that are alike stay near", """
                    {"params":{"outputDimensions":2,"perplexity":2,"iterations":300,"learningRate":10,"seed":42},
                     "actions":[
                       {"name":"fitTransform","data":{"samples":[[170,70,42],[160,55,38],[180,85,44],[155,50,37],[175,78,43]]}}],
                     "mode":"sync"}"""),
            new Example("com.merlab.signals.experimental.ml.Fixed2DTsneAlternative",
                    "an older way to write it, always with two numbers", """
                    {"params":{"perplexity":2,"iterations":300,"learningRate":10,"seed":42},
                     "actions":[
                       {"name":"fitTransform","data":{"samples":[[170,70,42],[160,55,38],[180,85,44],[155,50,37],[175,78,43]]}}],
                     "mode":"sync"}""")
    );

    private GroupExamples() {
    }
}
