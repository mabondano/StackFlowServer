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

/** The requests of {@link AlgorithmExamples} for networks that remember what came before (E13). */
final class RecurrentExamples {

    private static final String PROCESSOR = "com.merlab.signals.nn.processor.";
    private static final String TRAINER = "com.merlab.signals.nn.trainer.";
    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E13.1
            new Example(PROCESSOR + "ElmanRNNProcessor",
                    "a network with memory learns to repeat the value before; predictStateful goes on where it stopped", """
                    {"params":{"hiddenSize":2,"seed":42},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},
                         "epochs":600,"learningRate":0.2},"errorEvery":120},
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}},
                       {"name":"predictStateful","data":{"sequence":[1,0]}},
                       {"name":"predictStateful","data":{"sequence":[1]}},
                       {"name":"step","data":{"input":0}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":0}},
                       {"name":"setOutputBias","data":{"value":0.5}},
                       {"name":"step","data":{"input":0}},
                       {"name":"updateParameters","data":{
                         "inputWeights":[0.5,-0.3],"recurrentWeights":[[0.1,0.2],[-0.2,0.3]],"hiddenBiases":[0,0.1],
                         "outputWeights":[0.2,0.4],"outputBias":0.5}},
                       {"name":"predict","data":{"sequence":[1,0,1]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "ElmanRNNTrainer",
                    "the trainer itself; the answer is the trained network with all its weights", """
                    {"actions":[
                       {"name":"train","data":{"model":{"hiddenSize":2,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}},
                       {"name":"trainWithErrors","data":{"model":{"hiddenSize":2,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}}],
                     "mode":"sync"}"""),
            // E13.2
            new Example(PROCESSOR + "LSTMProcessor memory",
                    "the same task; its gates decide what to keep and what to forget", """
                    {"params":{"hiddenSize":2,"seed":42},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},
                         "epochs":1500,"learningRate":0.5},"errorEvery":300},
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}},
                       {"name":"predictStateful","data":{"sequence":[1,0]}},
                       {"name":"predictStateful","data":{"sequence":[1]}},
                       {"name":"step","data":{"input":0}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":0}},
                       {"name":"setOutputBias","data":{"value":0.5}},
                       {"name":"step","data":{"input":0}},
                       {"name":"updateParameters","data":{
                         "inputGateWeights":[0.5,-0.3],"forgetGateWeights":[0.2,0.4],"outputGateWeights":[0.3,0.1],
                         "candidateWeights":[1,-1],"inputGateRecurrentWeights":[[0.1,0.2],[-0.2,0.3]],
                         "forgetGateRecurrentWeights":[[0.3,0],[0,0.3]],"outputGateRecurrentWeights":[[0,0.1],[0.1,0]],
                         "candidateRecurrentWeights":[[0.5,0],[0,-0.5]],"inputGateBiases":[0,0],
                         "forgetGateBiases":[1,1],"outputGateBiases":[0,0.2],"candidateBiases":[0,0],
                         "outputWeights":[1,0.5],"outputBias":0.1}},
                       {"name":"predict","data":{"sequence":[1,0,1]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "LSTMTrainer",
                    "the trainer itself; the answer is the trained network with all its weights", """
                    {"actions":[
                       {"name":"train","data":{"model":{"hiddenSize":2,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}},
                       {"name":"trainWithErrors","data":{"model":{"hiddenSize":2,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}}],
                     "mode":"sync"}"""),
            // E13.3
            new Example(PROCESSOR + "GRUProcessor",
                    "the same task with fewer gates than an LSTM", """
                    {"params":{"hiddenSize":2,"seed":42},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},
                         "epochs":1500,"learningRate":0.5},"errorEvery":300},
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}},
                       {"name":"predictStateful","data":{"sequence":[1,0]}},
                       {"name":"predictStateful","data":{"sequence":[1]}},
                       {"name":"step","data":{"input":0}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":0}},
                       {"name":"setOutputBias","data":{"value":0.5}},
                       {"name":"step","data":{"input":0}},
                       {"name":"updateParameters","data":{
                         "updateGateWeights":[0.5,-0.3],"resetGateWeights":[0.2,0.4],"candidateWeights":[1,-1],
                         "updateRecurrent":[[0.1,0.2],[-0.2,0.3]],"resetRecurrent":[[0.3,0],[0,0.3]],
                         "candidateRecurrent":[[0.5,0],[0,-0.5]],"updateBiases":[0,0],"resetBiases":[1,1],
                         "candidateBiases":[0,0.2],"outputWeights":[1,0.5],"outputBias":0.1}},
                       {"name":"predict","data":{"sequence":[1,0,1]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "GRUTrainer",
                    "the trainer itself; the answer is the trained network with all its weights", """
                    {"actions":[
                       {"name":"train","data":{"model":{"hiddenSize":2,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}},
                       {"name":"trainWithErrors","data":{"model":{"hiddenSize":2,"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}}],
                     "mode":"sync"}"""),
            // E13.4
            new Example(PROCESSOR + "BidirectionalRNNProcessor",
                    "one part reads backwards and finds the value that comes after; predict joins both parts", """
                    {"params":{"hiddenSize":2,"forwardSeed":1,"backwardSeed":2},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,1,0,1],[0,1,0,1,0]]},
                         "epochs":600,"learningRate":0.2},"errorEvery":120},
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}},
                       {"name":"predictChannels","data":{"sequence":[0,1,1,0,0]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "BidirectionalRNNTrainer",
                    "the trainer itself; the answer is the trained network with all its weights", """
                    {"actions":[
                       {"name":"train","data":{"model":{"hiddenSize":2,"forwardSeed":1,"backwardSeed":2},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}},
                       {"name":"trainWithErrors","data":{"model":{"hiddenSize":2,"forwardSeed":1,"backwardSeed":2},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}}],
                     "mode":"sync"}"""),
            // E13.5
            new Example(PROCESSOR + "BidirectionalLSTMProcessor",
                    "one part reads backwards and finds the value that comes after; predict joins both parts", """
                    {"params":{"hiddenSize":2,"forwardSeed":1,"backwardSeed":2},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,1,0,1],[0,1,0,1,0]]},
                         "epochs":1500,"learningRate":0.5},"errorEvery":300},
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}},
                       {"name":"predictChannels","data":{"sequence":[0,1,1,0,0]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "BidirectionalLSTMTrainer",
                    "the trainer itself; the answer is the trained network with all its weights", """
                    {"actions":[
                       {"name":"train","data":{"model":{"hiddenSize":2,"forwardSeed":1,"backwardSeed":2},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}},
                       {"name":"trainWithErrors","data":{"model":{"hiddenSize":2,"forwardSeed":1,"backwardSeed":2},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}}],
                     "mode":"sync"}"""),
            // E13.6
            new Example(PROCESSOR + "ClockworkRNNProcessor",
                    "a fast part works at every step, a slow one only at every second step", """
                    {"params":{"periods":[1,2],"moduleWidths":[2,1],"seed":42},
                     "actions":[
                       {"name":"train","data":{"data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},
                         "epochs":600,"learningRate":0.2},"errorEvery":120},
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}},
                       {"name":"moduleWidth","data":{"module":0}},
                       {"name":"moduleOffset","data":{"module":1}},
                       {"name":"moduleOfUnit","data":{"unit":2}},
                       {"name":"isConnectionAllowed","data":{"targetUnit":2,"sourceUnit":0}},
                       {"name":"predictStateful","data":{"sequence":[1,0]}},
                       {"name":"predictStateful","data":{"sequence":[1]}},
                       {"name":"step","data":{"input":0}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":0}},
                       {"name":"updateParameters","data":{
                         "inputWeights":[0.5,-0.3,0.2],"recurrentWeights":[[0.1,0.2,0.3],[-0.2,0.3,0.1],[0,0,0.4]],
                         "hiddenBiases":[0,0.1,0],"outputWeights":[0.2,0.4,1],"outputBias":0.5}},
                       {"name":"predict","data":{"sequence":[1,0,1]}}],
                     "mode":"sync"}"""),
            new Example(TRAINER + "ClockworkRNNTrainer",
                    "the trainer itself; the answer is the trained network with all its weights", """
                    {"actions":[
                       {"name":"train","data":{"model":{"periods":[1,2],"moduleWidths":[2,1],"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}},
                       {"name":"trainWithErrors","data":{"model":{"periods":[1,2],"moduleWidths":[2,1],"seed":42},
                         "data":{"inputs":[[1,0,1,1,0],[0,0,1,0,1]],
                         "targets":[[0,1,0,1,1],[0,0,0,1,0]]},"epochs":20,"learningRate":0.2}}],
                     "mode":"sync"}"""),
            // E13.7
            new Example(ML + "ReservoirComputingProcessor",
                    "a fixed random memory; only the last step is learned, and predict takes the answer of fitReadout", """
                    {"params":{"reservoirSize":3,"seed":42},
                     "actions":[
                       {"name":"fitReadout","data":{"sequences":[[-1,-0.5],[0,0],[1,0.5]],
                         "targets":[-1,0,1],"ridge":0.000001}},
                       {"name":"predict","data":{"sequence":[0.8,0.4],
                         "model":{"weights":[0.8731718934303171,0.49451339954287027,0.7619876247787697],"bias":0}}},
                       {"name":"finalState","data":{"sequence":[0,0.5,1]}},
                       {"name":"stateTrajectory","data":{"sequence":[0,0.5,1]}},
                       {"name":"stateTrajectory","data":{"sequence":[0,0.5],"initialState":[0.1,0.2,0.3]}}],
                     "mode":"sync"}"""),
            // E13.8
            new Example(ML + "ExtremeLearningMachineProcessor",
                    "it learns XOR in one calculation, without epochs", """
                    {"create":"train",
                     "params":{"inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[[0],[1],[1],[0]],
                       "hiddenWidth":6,"activation":"TANH","inputScale":2,"ridge":0.0001,"seed":42},
                     "actions":[
                       {"name":"predictAll","data":{"inputs":[[0,0],[0,1],[1,0],[1,1]]}},
                       {"name":"predict","data":{"input":[1,0]}}],
                     "mode":"sync"}"""),
            new Example(ML + "RBFNetworkProcessor",
                    "it learns XOR from the distance to four known points", """
                    {"create":"train",
                     "params":{"centers":[[0,0],[0,1],[1,0],[1,1]],"gamma":2,
                       "inputs":[[0,0],[0,1],[1,0],[1,1]],"targets":[0,1,1,0],"ridge":0.0001},
                     "actions":[
                       {"name":"predictAll","data":{"inputs":[[0,0],[0,1],[1,0],[1,1]]}},
                       {"name":"predict","data":{"input":[0.9,0.1]}}],
                     "mode":"sync"}""")
    );

    private RecurrentExamples() {
    }
}
