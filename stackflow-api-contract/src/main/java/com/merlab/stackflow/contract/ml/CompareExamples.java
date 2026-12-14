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

/** The requests of {@link AlgorithmExamples} that compare, compose and learn to learn (E28). */
final class CompareExamples {

    private static final String ML = "com.merlab.signals.ml.";
    private static final String NN = "com.merlab.signals.nn.processor.";

    static final List<Example> ALL = List.of(
            // E28.1
            new Example(NN + "SiameseNetworkProcessor",
                    "two inputs through the same network: close inputs give a similarity near 1", """
                    {"params":{"inputWidth":2,"embeddingWidth":2,"distanceScale":1,"seed":7},
                     "actions":[
                       {"name":"predict","data":{"features":[1,0,1,0.1]}},
                       {"name":"encode","data":{"input":[1,0]}},
                       {"name":"similarity","data":{"left":[1,0],"right":[1,0.1]}},
                       {"name":"updateParameters","data":{"values":[1,0,0,1,0,0]}},
                       {"name":"distance","data":{"left":[1,0],"right":[0,1]}}],
                     "mode":"sync"}"""),
            // E28.2
            new Example(NN + "TripletNetworkProcessor",
                    "an anchor, a similar input and a different one: the loss is 0 when they are far enough apart", """
                    {"params":{"inputWidth":2,"embeddingWidth":2,"margin":0.5,"seed":7},
                     "actions":[
                       {"name":"predict","data":{"features":[1,0,1,0.1,0,1]}},
                       {"name":"encode","data":{"input":[1,0]}},
                       {"name":"distance","data":{"left":[1,0],"right":[0,1]}},
                       {"name":"updateParameters","data":{"values":[1,0,0,1,0,0]}},
                       {"name":"loss","data":{"anchor":[1,0],"positive":[1,0.1],"negative":[0,1]}}],
                     "mode":"sync"}"""),
            // E28.3
            new Example(NN + "RelationNetworkProcessor",
                    "it compares every pair of objects and adds up what it finds", """
                    {"params":{"featureWidth":1,"hiddenWidth":3,"seed":7},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2]}},
                       {"name":"forward","data":{"objects":[[1],[2]]}},
                       {"name":"updateParameters","data":{"values":[1,0,0,1,0,0,0,0,0,1,1,1,0]}},
                       {"name":"forward","data":{"objects":[[1],[2]]}}],
                     "mode":"sync"}"""),
            // E28.4
            new Example(NN + "CapsuleNetworkProcessor",
                    "groups of neurons (capsules) agree by routing; predict gives the length of each output capsule", """
                    {"params":{"inputCapsules":2,"inputWidth":1,"outputCapsules":2,"outputWidth":2,
                      "routingIterations":3,"seed":7},
                     "actions":[
                       {"name":"predict","data":{"features":[1,0.5]}},
                       {"name":"forward","data":{"capsules":[[1],[0.5]]}},
                       {"name":"updateParameters","data":{"values":[1,0,0,1,0,1,1,0]}},
                       {"name":"predict","data":{"features":[1,0.5]}}],
                     "mode":"sync"}"""),
            // E28.5
            new Example(NN + "NeuralModuleNetworkProcessor",
                    "small modules joined as a graph: x and -x, keep the positive one, add up: |x|", """
                    {"params":{"inputWidth":1,
                       "nodes":[{"module":{"class":"NeuralModuleNetworkProcessor.affine","weights":[[1],[-1]],
                         "bias":[0,0]},"inputs":[]},
                         {"module":{"class":"NeuralModuleNetworkProcessor.relu"},"inputs":[0]},
                         {"module":{"class":"NeuralModuleNetworkProcessor.sum"},"inputs":[1]}],
                       "outputNode":2},
                     "actions":[
                       {"name":"predict","data":{"features":[-2,3]}},
                       {"name":"predictVectors","data":{"features":[-2,3]}},
                       {"name":"forward","data":{"input":[-2]}},
                       {"name":"affine","data":{"weights":[[1]],"bias":[0]}},
                       {"name":"relu"},
                       {"name":"tanh"},
                       {"name":"sum"}],
                     "mode":"sync"}"""),
            // E28.6
            new Example(NN + "HypernetworkProcessor",
                    "a network that writes the weights of another network from a context", """
                    {"params":{"contextWidth":1,"targetInputWidth":2,"targetOutputWidth":1,"seed":7},
                     "actions":[
                       {"name":"generateParameters","data":{"context":[1]}},
                       {"name":"apply","data":{"context":[1],"targetInput":[1,2]}},
                       {"name":"predict","data":{"features":[1,1,2]}},
                       {"name":"updateParameters","data":{"values":[1,0,1,0,0,0]}},
                       {"name":"generateParameters","data":{"context":[2]}}],
                     "mode":"sync"}"""),
            // E28.7
            new Example(NN + "MetaLearningNetworkProcessor",
                    "it adapts in a few steps to a new task from 2 examples (y = 2x) and answers for x = 3", """
                    {"params":{"featureWidth":1,"adaptationSteps":5,"innerLearningRate":0.1,"seed":7},
                     "actions":[
                       {"name":"predict","data":{"features":[1,2,3]}},
                       {"name":"adaptAndPredict","data":{"supportX":[[1],[2]],"supportY":[2,4],"query":[3]}},
                       {"name":"updateParameters","data":{"values":[1,0]}},
                       {"name":"adaptAndPredict","data":{"supportX":[[1],[2]],"supportY":[2,4],"query":[3]}}],
                     "mode":"sync"}"""),
            // E28.8
            new Example(NN + "NASGeneratedNetworkProcessor",
                    "it tries hidden layers of 1, 2 and 4 neurons and keeps the best one", """
                    {"params":{"candidateWidths":[1,2,4],"seed":7},
                     "actions":[
                       {"name":"search","data":{"inputs":[[0],[1],[2],[3]],"targets":[0,1,4,9]}},
                       {"name":"predict","data":{"features":[2]}}],
                     "mode":"sync"}"""),
            // E28.9
            new Example(ML + "KANFunctionLayerProcessor",
                    "a sum of curves, one per input: here 2 + 3² = 11", """
                    {"params":{"inputWidth":2,"degree":2,"coefficients":[[1,0],[0,1]],"bias":0},
                     "actions":[
                       {"name":"apply","data":{"input":[2,3]}},
                       {"name":"updateCoefficients","data":{"coefficients":[[1,1],[0,0]],"bias":1}},
                       {"name":"apply","data":{"input":[2,3]}}],
                     "mode":"sync"}"""),
            new Example(ML + "KANFunctionLayerTrainer",
                    "it finds the curve x² from 4 points; meanSquaredError measures a model", """
                    {"params":{"regularization":0.001},
                     "actions":[
                       {"name":"train","data":{"inputWidth":1,"degree":2,"inputs":[[0],[1],[2],[3]],"targets":[0,1,4,9]}},
                       {"name":"meanSquaredError","data":{"model":{"inputWidth":1,"degree":2,"coefficients":[[0,1]],
                         "bias":0},"inputs":[[0],[1],[2],[3]],"targets":[0,1,4,9]}}],
                     "mode":"sync"}""")
    );

    private CompareExamples() {
    }
}
