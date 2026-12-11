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

/** The requests of {@link AlgorithmExamples} for basic neural networks (E8). */
final class NetworkExamples {

    private static final String NN = "com.merlab.signals.nn.";
    private static final String PROCESSOR = NN + "processor.";
    private static final String TRAINER = NN + "trainer.";

    static final List<Example> ALL = List.of(
            // E8.1
            new Example(PROCESSOR + "ActivationFunctions", "one function by its name: SIGMOID, RELU, TANH ...", """
                    {"create":"SIGMOID",
                     "actions":[
                       {"name":"apply","data":{"x":0.5}},
                       {"name":"derivative","data":{"x":0.5}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "ELUActivation", "below 0 it bends towards -alpha", """
                    {"params":{"alpha":0.3},
                     "actions":[{"name":"apply","data":{"x":-2}},{"name":"derivative","data":{"x":-2}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "LeakyReLUActivation", "below 0 it keeps alpha of the value", """
                    {"params":{"alpha":0.3},
                     "actions":[{"name":"apply","data":{"x":-2}},{"name":"derivative","data":{"x":-2}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "PReLUActivation", "below 0 it keeps alpha of the value", """
                    {"params":{"alpha":0.3},
                     "actions":[{"name":"apply","data":{"x":-2}},{"name":"derivative","data":{"x":-2}}],
                     "mode":"sync"}"""),
            // E8.2
            new Example(PROCESSOR + "VectorActivationFunctions", "a list of numbers becomes probabilities", """
                    {"create":"SOFTMAX",
                     "actions":[
                       {"name":"apply","data":{"values":[1,2,3]}}],
                     "mode":"sync"}"""),
            new Example(NN + "distance.DistanceMetrics", "how far two points are, with every measure", """
                    {"actions":[
                       {"name":"euclidean","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"manhattan","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"chebyshev","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"cosine","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"hamming","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"canberra","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"brayCurtis","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"jaccard","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"sorensenDice","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"pearson","data":{"a":[1,0,2],"b":[0.5,1,2]}},
                       {"name":"minkowski","data":{"a":[1,0,2],"b":[0.5,1,2],"p":3}},
                       {"name":"mahalanobis","data":{"a":[1,0,2],"b":[0.5,1,2],"invCov":[[1,0,0],[0,2,0],[0,0,0.5]]}},
                       {"name":"computeDistance","data":{"metric":"MINKOWSKI","a":[1,0,2],"b":[0.5,1,2],"params":[3]}},
                       {"name":"computeDistance","data":{"metric":"EUCLIDEAN","sa":[1,0,2],"sb":[0.5,1,2],"params":[]}}],
                     "mode":"sync"}""")
    );

    private NetworkExamples() {
    }
}
