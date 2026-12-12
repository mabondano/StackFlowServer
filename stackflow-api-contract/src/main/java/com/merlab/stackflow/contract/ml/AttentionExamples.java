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

/** The requests of {@link AlgorithmExamples} for attention and Transformers (E17). */
final class AttentionExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E17.1
            new Example(ML + "SelfAttentionProcessor",
                    "each value looks at all the others and takes mostly the largest; a list of signals goes one by one", """
                    {"params":{"temperature":1},
                     "actions":[
                       {"name":"apply","data":{"input":[1,2,3,10]}},
                       {"name":"apply","data":{"inputs":[[1,0,0],[0,5,0]]}},
                       {"name":"getTemperature"}],
                     "mode":"sync"}"""),
            // E17.2
            new Example(ML + "AttentionNetworkProcessor",
                    "three heads with different temperatures; a high one looks at everything more evenly", """
                    {"params":{"temperatures":[0.5,1,4]},
                     "actions":[
                       {"name":"apply","data":{"input":[1,2,3,10]}},
                       {"name":"apply","data":{"inputs":[[1,0,0],[0,5,0]]}},
                       {"name":"headCount"}],
                     "mode":"sync"}"""),
            // E17.3
            new Example(ML + "TransformerProcessor",
                    "one block: attention, then a small layer that squeezes the values between -1 and 1", """
                    {"params":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0},
                     "actions":[
                       {"name":"apply","data":{"input":[1,2,3,10]}},
                       {"name":"apply","data":{"inputs":[[1,0,0],[0,5,0]]}},
                       {"name":"temperature"},
                       {"name":"feedForwardScale"}],
                     "mode":"sync"}"""),
            // E17.4
            new Example(ML + "EncoderTransformerProcessor",
                    "two Transformer blocks, one after the other", """
                    {"params":{"layers":[{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0},
                       {"temperature":2,"feedForwardScale":1,"feedForwardBias":0.1}]},
                     "actions":[
                       {"name":"encode","data":{"input":[1,2,3,10]}},
                       {"name":"encode","data":{"inputs":[[1,0,0],[0,5,0]]}},
                       {"name":"depth"}],
                     "mode":"sync"}"""),
            // E17.5
            new Example(ML + "DecoderTransformerProcessor",
                    "each value only sees itself and the ones before it, as when text is written", """
                    {"params":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0},
                     "actions":[
                       {"name":"apply","data":{"input":[1,2,3,10]}},
                       {"name":"apply","data":{"inputs":[[1,0,0],[0,5,0]]}}],
                     "mode":"sync"}"""),
            // E17.6
            new Example(ML + "EncoderDecoderTransformerProcessor",
                    "the encoder reads the source; the decoder continues from the beginning of the answer", """
                    {"params":{"encoder":{"layers":[{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}]},
                       "decoder":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0}},
                     "actions":[
                       {"name":"decode","data":{"source":[1,2,3,10],"targetPrefix":[1,2]}},
                       {"name":"decode","data":{"source":[[1,2],[0,5]],"targetPrefix":[[1],[2]]}},
                       {"name":"encoderDepth"}],
                     "mode":"sync"}"""),
            // E17.7
            new Example(ML + "LongformerProcessor",
                    "for long inputs: each value looks only at its neighbours; position 0 looks at all", """
                    {"params":{"windowRadius":1,"temperature":1,"globalPositions":[0]},
                     "actions":[
                       {"name":"apply","data":{"input":[1,2,3,10,4,5]}},
                       {"name":"windowRadius"},
                       {"name":"globalPositions"}],
                     "mode":"sync"}"""),
            // E17.8
            new Example(ML + "ReformerProcessor",
                    "values go into buckets and only look inside their own: positives and negatives stay apart", """
                    {"params":{"bucketCount":2,"temperature":1},
                     "actions":[
                       {"name":"apply","data":{"input":[1,2,3,10,-4,-5]}},
                       {"name":"bucketCount"}],
                     "mode":"sync"}"""),
            // E17.9
            new Example(ML + "PerformerProcessor",
                    "a fast approximation of attention with a few features", """
                    {"params":{"featureScale":1},
                     "actions":[
                       {"name":"apply","data":{"input":[1,2,3,10]}},
                       {"name":"featureDimension"}],
                     "mode":"sync"}"""),
            // E17.10
            new Example(ML + "PerceiverProcessor",
                    "a long input is summarized into a few numbers (latents)", """
                    {"params":{"latentCount":2,"latentScale":1},
                     "actions":[
                       {"name":"encode","data":{"input":[1,2,3,10,4,5]}},
                       {"name":"latentCount"}],
                     "mode":"sync"}"""),
            // E17.11
            new Example(ML + "PerceiverIOProcessor",
                    "the summary of the Perceiver answers any number of questions (queries)", """
                    {"params":{"perceiver":{"latentCount":2,"latentScale":1},"queryCount":3,"queryScale":1},
                     "actions":[
                       {"name":"decode","data":{"input":[1,2,3,10,4,5]}},
                       {"name":"queryCount"}],
                     "mode":"sync"}"""),
            // E17.12
            new Example(ML + "MixtureOfExpertsProcessor",
                    "two experts as RPN formulas: the first adds, the second subtracts; x0 larger chooses the first", """
                    {"params":{"inputDimension":2,"outputDimension":1,"experts":["x0 x1 +","x0 x1 -"],
                      "routingWeights":[[1,0],[0,1]]},
                     "actions":[
                       {"name":"selectExpert","data":{"input":[5,1]}},
                       {"name":"predict","data":{"input":[5,1]}},
                       {"name":"selectExpert","data":{"input":[1,5]}},
                       {"name":"predict","data":{"input":[1,5]}}],
                     "mode":"sync"}"""),
            new Example(ML + "TrainableMixtureOfExpertsProcessor",
                    "two experts learn |x|; afterwards the second answers for x = -2", """
                    {"create":"random",
                     "params":{"inputDimension":1,"outputDimension":1,"expertCount":2,"topK":1,"seed":1,"scale":0.5},
                     "actions":[
                       {"name":"train","trainerParams":{"epochs":500,"learningRate":0.3,"gradientStep":0.0001},
                         "data":{"inputs":[[-2],[-1],[1],[2]],"targets":[[2],[1],[1],[2]]}},
                       {"name":"predict","data":{"input":[-2]}},
                       {"name":"selectedExperts","data":{"input":[-2]}},
                       {"name":"routingProbabilities","data":{"input":[-2]}},
                       {"name":"expertOutput","data":{"expert":0,"input":[-2]}},
                       {"name":"parameterCount","data":{"inputDimension":1,"outputDimension":1,"expertCount":2}},
                       {"name":"withParameters","data":{"newParameters":[0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1]}}],
                     "mode":"sync"}"""),
            new Example(ML + "TrainableMixtureOfExpertsTrainer",
                    "the trainer itself; meanSquaredError says how wrong a model is before training", """
                    {"params":{"epochs":500,"learningRate":0.3,"gradientStep":0.0001},
                     "actions":[
                       {"name":"train","data":{"initial":{"inputDimension":1,"outputDimension":1,"expertCount":2,
                         "topK":1,"seed":1,"scale":0.5,"class":"TrainableMixtureOfExpertsProcessor.random"},
                         "inputs":[[-2],[-1],[1],[2]],"targets":[[2],[1],[1],[2]]}},
                       {"name":"meanSquaredError","data":{"model":{"inputDimension":1,"outputDimension":1,
                         "expertCount":2,"topK":1,"seed":1,"scale":0.5,
                         "class":"TrainableMixtureOfExpertsProcessor.random"},"inputs":[[-2],[-1],[1],[2]],
                         "targets":[[2],[1],[1],[2]]}}],
                     "mode":"sync"}"""),
            // E17.13
            new Example(ML + "MoETransformerProcessor",
                    "a Transformer block followed by two experts: the second doubles the values", """
                    {"params":{"transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0},
                       "experts":{"inputDimension":3,"outputDimension":3,"experts":["x","x 2 *"],
                         "routingWeights":[[1,0,0],[0,0,1]]}},
                     "actions":[
                       {"name":"apply","data":{"input":[1,2,3]}},
                       {"name":"expertCount"}],
                     "mode":"sync"}""")
    );

    private AttentionExamples() {
    }
}
