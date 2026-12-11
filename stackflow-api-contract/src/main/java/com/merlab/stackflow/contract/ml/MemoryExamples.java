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

/** The requests of {@link AlgorithmExamples} for networks with a memory and energy networks (E15). */
final class MemoryExamples {

    private static final String PROCESSOR = "com.merlab.signals.nn.processor.";
    private static final String TRAINER = "com.merlab.signals.nn.trainer.";
    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E15.1
            new Example(ML + "HopfieldProcessor",
                    "it repairs a damaged pattern; the known one has less energy", """
                    {"params":{},
                     "actions":[
                       {"name":"fit","data":{"patterns":[[1,1,1,1,-1,-1,-1,-1],[1,-1,1,-1,1,-1,1,-1]]}},
                       {"name":"recall","data":{"input":[1,1,1,-1,-1,-1,-1,-1],"maxIterations":10}},
                       {"name":"energy","data":{"state":[1,1,1,-1,-1,-1,-1,-1]}},
                       {"name":"energy","data":{"state":[1,1,1,1,-1,-1,-1,-1]}}],
                     "mode":"sync"}"""),
            // E15.2
            new Example(ML + "BoltzmannMachineProcessor",
                    "it learns that the first two go together and the third one alone", """
                    {"params":{"weights":[[0,0,0],[0,0,0],[0,0,0]],"biases":[0,0,0],"temperature":1,"seed":42},
                     "actions":[
                       {"name":"trainContrastiveDivergence","data":{"data":[[1,1,0],[0,0,1]],
                         "epochs":300,"learningRate":0.1,"gibbsSteps":1,"trainingSeed":7}},
                       {"name":"probabilityOfOne","data":{"index":1,"state":[1,0,0]}},
                       {"name":"probabilityOfOne","data":{"index":1,"state":[0,0,1]}},
                       {"name":"energy","data":{"state":[1,1,0]}},
                       {"name":"energy","data":{"state":[1,0,1]}},
                       {"name":"sample","data":{"initialState":[1,0,0],"sweeps":5}}],
                     "mode":"sync"}"""),
            new Example(ML + "RestrictedBoltzmannMachineProcessor",
                    "it learns two patterns and completes a half one", """
                    {"params":{"weights":[[0.1,0.1,-0.1,-0.1],[-0.1,-0.1,0.1,0.1]],
                       "visibleBiases":[0,0,0,0],"hiddenBiases":[0,0],"temperature":1,"seed":42},
                     "actions":[
                       {"name":"trainContrastiveDivergence","data":{"data":[[1,1,0,0],[0,0,1,1]],
                         "epochs":300,"learningRate":0.2,"gibbsSteps":1,"trainingSeed":7}},
                       {"name":"hiddenProbabilities","data":{"visible":[1,1,0,0]}},
                       {"name":"visibleProbabilities","data":{"hidden":[1,0]}},
                       {"name":"reconstructionProbabilities","data":{"initialVisible":[1,0,0,0],"sweeps":1}},
                       {"name":"sampleVisible","data":{"initialVisible":[1,0,0,0],"sweeps":3}}],
                     "mode":"sync"}"""),
            // E15.3
            new Example(ML + "DeepBeliefNetworkProcessor",
                    "two layers learn one after the other; each pattern gets its own code", """
                    {"create":"trainGreedy",
                     "params":{"data":[[1,1,0,0],[0,0,1,1]],"hiddenWidths":[3,2],"epochs":300,
                       "learningRate":0.2,"gibbsSteps":1,"temperature":1,"seed":42},
                     "actions":[
                       {"name":"infer","data":{"input":[1,1,0,0]}},
                       {"name":"infer","data":{"input":[0,0,1,1]}},
                       {"name":"infer","data":{"input":[1,0,0,0]}}],
                     "mode":"sync"}"""),
            new Example(ML + "DeepBoltzmannMachineProcessor",
                    "the same patterns with three layers that influence each other", """
                    {"params":{"weights":[[[0.1,0.1,-0.1,-0.1],[-0.1,-0.1,0.1,0.1]],[[0.1,-0.1]]],
                       "biases":[[0,0,0,0],[0,0],[0]],"temperature":1,"seed":42},
                     "actions":[
                       {"name":"trainContrastiveDivergence","data":{"data":[[1,1,0,0],[0,0,1,1]],
                         "epochs":300,"learningRate":0.2,"gibbsSteps":1,"trainingSeed":7}},
                       {"name":"reconstructionProbabilities","data":{"visible":[1,0,0,0],"sweeps":3}},
                       {"name":"energy","data":{"state":[[1,1,0,0],[0,1],[0]]}},
                       {"name":"energy","data":{"state":[[1,0,1,0],[0,1],[0]]}},
                       {"name":"probabilityOfOne","data":{"layer":0,"unit":1,"state":[[1,0,0,0],[0,1],[0]]}},
                       {"name":"sample","data":{"initialState":[[1,1,0,0],[0,0],[0]],"sweeps":3}},
                       {"name":"layerSize","data":{"layer":1}}],
                     "mode":"sync"}"""),
            // E15.4
            new Example(ML + "MemoryNetworkProcessor",
                    "it looks for the row whose key fits; the answer is that row plus the question", """
                    {"params":{"keys":[[1,0,0],[0,1,0],[0,0,1]],
                       "values":[[101,102,103],[201,202,203],[301,302,303]],"hops":1,"temperature":0.1},
                     "actions":[
                       {"name":"attentionWeights","data":{"query":[0,1,0]}},
                       {"name":"read","data":{"query":[0,1,0]}}],
                     "mode":"sync"}"""),
            new Example(ML + "EndToEndMemoryNetworkProcessor",
                    "two hops: the first row leads to the second, and that one to the third", """
                    {"params":{"keys":[[1,0,0],[0,1,0],[0,0,1]],"values":[[0,1,0],[0,0,1],[1,0,0]],
                       "queryUpdate":[[3,0,0],[0,3,0],[0,0,3]],"hops":2,"temperature":0.1},
                     "actions":[
                       {"name":"attentionWeights","data":{"query":[1,0,0]}},
                       {"name":"answer","data":{"query":[1,0,0]}}],
                     "mode":"sync"}"""),
            // E15.5
            new Example(PROCESSOR + "NeuralTuringMachineProcessor",
                    "a network with its own memory learns to repeat the value before", """
                    {"params":{"memoryRows":4,"memoryWidth":1,"controllerSize":3,"readHeadCount":1,"writeHeadCount":1,
                      "seed":42},
                     "actions":[
                       {"name":"train","data":{
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],"targets":[[0,1,0,1,1],[0,0,0,1,0]]},
                         "epochs":500,"learningRate":0.02}},
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "NeuralTuringMachineProcessor by hand",
                    "writing to the memory and reading from it, without training", """
                    {"params":{"memoryRows":3,"memoryWidth":1,"controllerSize":1,"readHeadCount":1,"writeHeadCount":1,
                       "writeRate":1,"readScale":1,"seed":42},
                     "actions":[
                       {"name":"write","data":{"key":0,"sharpness":1,"erase":0,"add":3}},
                       {"name":"read","data":{"key":1,"sharpness":1}},
                       {"name":"addressWeights","data":{"key":1,"sharpness":1}},
                       {"name":"resetMemory"},
                       {"name":"read","data":{"key":1,"sharpness":1}},
                       {"name":"predictStateful","data":{"sequence":[1,0]}},
                       {"name":"step","data":{"input":0}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":0}},
                       {"name":"updateParameters","data":{"parameters":[
                         0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,
                         0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1]}},
                       {"name":"predict","data":{"sequence":[1,0]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "NeuralTuringMachineTrainer",
                    "the trainer itself; the answer is the trained network with all its weights", """
                    {"params":{"perturbation":0.02,"seed":71},
                     "actions":[
                       {"name":"train","data":{
                         "model":{"memoryRows":4,"memoryWidth":1,"controllerSize":3,"readHeadCount":1,
                           "writeHeadCount":1,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],"targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,
                           "learningRate":0.02}},
                       {"name":"trainWithErrors","data":{
                         "model":{"memoryRows":4,"memoryWidth":1,"controllerSize":3,"readHeadCount":1,
                           "writeHeadCount":1,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],"targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,
                           "learningRate":0.02}},
                       {"name":"meanSquaredError","data":{
                         "model":{"memoryRows":4,"memoryWidth":1,"controllerSize":3,"readHeadCount":1,
                           "writeHeadCount":1,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],"targets":[[0,1,0,1,1],[0,0,0,1,0]]}}}],
                     "mode":"sync"}"""),
            // E15.6
            new Example(PROCESSOR + "DifferentiableComputerProcessor",
                    "a network that also remembers the order in which it wrote learns the same task", """
                    {"params":{"memoryRows":4,"memoryWidth":1,"controllerSize":3,"readHeadCount":1,"seed":42},
                     "actions":[
                       {"name":"train","data":{
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],"targets":[[0,1,0,1,1],[0,0,0,1,0]]},
                         "epochs":500,"learningRate":0.02}},
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "DifferentiableComputerProcessor by hand",
                    "two values go to different places of the memory and come back", """
                    {"params":{"memoryRows":3,"memoryWidth":1,"controllerSize":1,"readHeadCount":1,
                       "writeRate":1,"temperature":1,"seed":42},
                     "actions":[
                       {"name":"write","data":{"key":10,"value":5,"erase":1}},
                       {"name":"write","data":{"key":-10,"value":3,"erase":1}},
                       {"name":"attentionWeights","data":{"input":10}},
                       {"name":"read","data":{"key":10}},
                       {"name":"read","data":{"key":-10}},
                       {"name":"resetMemory"},
                       {"name":"predictWithKeys","data":{"keys":[10,-10],"values":[5,3]}},
                       {"name":"predictStateful","data":{"sequence":[1,0]}},
                       {"name":"step","data":{"input":0}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":0}},
                       {"name":"updateParameters","data":{"parameters":[
                         0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,
                         0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1]}},
                       {"name":"predict","data":{"sequence":[1,0]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "DifferentiableComputerTrainer",
                    "the trainer itself; the answer is the trained network with all its weights", """
                    {"params":{"perturbation":0.02,"seed":83},
                     "actions":[
                       {"name":"train","data":{
                         "model":{"memoryRows":4,"memoryWidth":1,"controllerSize":3,"readHeadCount":1,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],"targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,
                           "learningRate":0.02}},
                       {"name":"trainWithErrors","data":{
                         "model":{"memoryRows":4,"memoryWidth":1,"controllerSize":3,"readHeadCount":1,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],"targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,
                           "learningRate":0.02}},
                       {"name":"meanSquaredError","data":{
                         "model":{"memoryRows":4,"memoryWidth":1,"controllerSize":3,"readHeadCount":1,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],"targets":[[0,1,0,1,1],[0,0,0,1,0]]}}}],
                     "mode":"sync"}""")
    );

    private MemoryExamples() {
    }
}
