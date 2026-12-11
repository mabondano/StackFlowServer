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

/** The requests of {@link AlgorithmExamples} for state space models (E14). */
final class StateSpaceExamples {

    private static final String PROCESSOR = "com.merlab.signals.nn.processor.";
    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E14.1
            new Example(ML + "StateSpaceSequenceProcessor",
                    "it finds the rule behind the numbers: keep 0.8 of the memory, add 0.2 of the new value", """
                    {"params":{"decay":0,"inputGain":1},
                     "actions":[
                       {"name":"train","trainerParams":{"epochs":500,"learningRate":0.5},
                         "data":{"sequences":[[1,0,0,0],[1,1,-1,0]],
                         "targetTrajectories":[[0.2,0.16,0.128,0.1024],[0.2,0.36,0.088,0.0704]]}},
                       {"name":"stateTrajectory","data":{"sequence":[1,1,1,1]}},
                       {"name":"finalState","data":{"sequence":[1,1,1,1]}}],
                     "mode":"sync"}"""),
            new Example(ML + "StateSpaceSequenceTrainer",
                    "the trainer itself; the answer is the trained model and its error", """
                    {"params":{"epochs":20,"learningRate":0.5},
                     "actions":[
                       {"name":"train","data":{"initial":{"decay":0,"inputGain":1},
                         "sequences":[[1,0,0,0],[1,1,-1,0]],
                         "targetTrajectories":[[0.2,0.16,0.128,0.1024],[0.2,0.36,0.088,0.0704]]}},
                       {"name":"meanSquaredError","data":{"model":{"decay":0.8,"inputGain":0.2},
                         "sequences":[[1,0,0,0],[1,1,-1,0]],
                         "targetTrajectories":[[0.2,0.16,0.128,0.1024],[0.2,0.36,0.088,0.0704]]}}],
                     "mode":"sync"}"""),
            // E14.2
            new Example(PROCESSOR + "S4Processor",
                    "a fast average minus a slow one, with two memories that forget at different speeds", """
                    {"params":{"stateSize":2,"decayMin":0.5,"decayMax":0.9,"seed":42},
                     "actions":[
                       {"name":"predict","data":{"sequence":[0,0,2,4,3,-1]}},
                       {"name":"updateParameters","data":{"values":[0.5,0.9,0.5,0.1,1,-1,0]}},
                       {"name":"predict","data":{"sequence":[0,0,2,4,3,-1]}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":2}},
                       {"name":"step","data":{"input":0}}],
                     "mode":"sync"}"""),
            // E14.3
            new Example(PROCESSOR + "S5Processor",
                    "the memories are connected, so it can repeat the value before", """
                    {"params":{"inputWidth":1,"stateSize":2,"outputWidth":1,"stabilityScale":0.9,"seed":42},
                     "actions":[
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}},
                       {"name":"updateParameters","data":{"values":[0,0,1,0,1,0,0,1]}},
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":[1]}},
                       {"name":"step","data":{"input":[0]}}],
                     "mode":"sync"}"""),
            // E14.4
            new Example(ML + "MambaSequenceProcessor",
                    "it learns to repeat the value before", """
                    {"create":"random",
                     "params":{"inputWidth":1,"stateWidth":2,"outputWidth":1,"convolutionWidth":2,"seed":42},
                     "actions":[
                       {"name":"train","trainerParams":{"epochs":300,"learningRate":0.05,"gradientStep":0.00001},
                         "data":{"sequences":[[[1],[0],[1],[1],[0]],[[0],[0],[1],[0],[1]]],
                         "targets":[[[0],[1],[0],[1],[1]],[[0],[0],[0],[1],[0]]]}},
                       {"name":"forward","data":{"sequence":[[0],[1],[1],[0],[0]]}},
                       {"name":"parameterCount","data":{"inputWidth":1,"stateWidth":1,"outputWidth":1,"convolutionWidth":1}},
                       {"name":"withParameters","data":{"newParameters":[0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,
                         0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1,0.1]}}],
                     "mode":"sync"}"""),
            new Example(ML + "MambaSequenceTrainer",
                    "the trainer itself, for a model with the 15 numbers that you give", """
                    {"params":{"epochs":20,"learningRate":0.05,"gradientStep":0.00001},
                     "actions":[
                       {"name":"train","data":{"initial":{"inputWidth":1,"stateWidth":1,"outputWidth":1,"convolutionWidth":1,
                         "parameters":[0.3,0.1,-0.2,0.1,0.2,0.4,0.1,0.3,0.2,0.5,0.1,-0.1,0.2,0.6,0.0]},
                         "sequences":[[[1],[0],[1],[1],[0]],[[0],[0],[1],[0],[1]]],
                         "targets":[[[0],[1],[0],[1],[1]],[[0],[0],[0],[1],[0]]]}},
                       {"name":"meanSquaredError","data":{"model":{"inputWidth":1,"stateWidth":1,"outputWidth":1,
                         "convolutionWidth":1,
                         "parameters":[0.3,0.1,-0.2,0.1,0.2,0.4,0.1,0.3,0.2,0.5,0.1,-0.1,0.2,0.6,0.0]},
                         "sequences":[[[1],[0],[1],[1],[0]],[[0],[0],[1],[0],[1]]],
                         "targets":[[[0],[1],[0],[1],[1]],[[0],[0],[0],[1],[0]]]}}],
                     "mode":"sync"}"""),
            // E14.5
            new Example(PROCESSOR + "MambaProcessor",
                    "the input decides: negative values are ignored and the memory stays", """
                    {"params":{"stateSize":1,"decayMin":0.5,"decayMax":0.9,"seed":42},
                     "actions":[
                       {"name":"predict","data":{"sequence":[1,-1,-1,2]}},
                       {"name":"updateParameters","data":{"values":[0.5,1,1,8,8,0]}},
                       {"name":"predict","data":{"sequence":[1,-1,-1,2]}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":1}},
                       {"name":"step","data":{"input":0}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "Mamba2Processor",
                    "two heads: one adds everything, the other ignores negative values", """
                    {"params":{"headCount":2,"headSize":1,"decayMin":0.5,"decayMax":0.9,"seed":42},
                     "actions":[
                       {"name":"predict","data":{"sequence":[1,-1,-1,2]}},
                       {"name":"updateParameters","data":{"values":[0.5,0.5,1,1,1,1,0,8,0,8,0]}},
                       {"name":"predict","data":{"sequence":[1,-1,-1,2]}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":1}},
                       {"name":"step","data":{"input":0}}],
                     "mode":"sync"}"""),
            // E14.6
            new Example(PROCESSOR + "GatedStateSpaceProcessor",
                    "a gate opens for positive values and closes for negative ones", """
                    {"params":{"stateSize":1,"seed":42},
                     "actions":[
                       {"name":"predict","data":{"sequence":[-1,1,-1,-1]}},
                       {"name":"updateParameters","data":{"values":[2,8,1,0]}},
                       {"name":"predict","data":{"sequence":[-1,1,-1,-1]}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":1}},
                       {"name":"step","data":{"input":0}}],
                     "mode":"sync"}"""),
            // E14.7
            new Example(PROCESSOR + "HyenaProcessor",
                    "a filter over the last values; this one repeats the value before", """
                    {"params":{"filterLength":3,"seed":42},
                     "actions":[
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}},
                       {"name":"updateParameters","data":{"values":[0,2,0,0,0]}},
                       {"name":"predict","data":{"sequence":[0,1,1,0,0]}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":1}},
                       {"name":"step","data":{"input":0}}],
                     "mode":"sync"}"""),
            // E14.8
            new Example(PROCESSOR + "RetNetProcessor",
                    "each head forgets at its own speed", """
                    {"params":{"headCount":2,"retentionMin":0.5,"retentionMax":0.9,"seed":42},
                     "actions":[
                       {"name":"predict","data":{"sequence":[1,0,0,0]}},
                       {"name":"updateParameters","data":{"values":[0.5,0.9,1,1,1,1,0]}},
                       {"name":"predict","data":{"sequence":[1,0,0,0]}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":1}},
                       {"name":"step","data":{"input":0}}],
                     "mode":"sync"}"""),
            new Example(PROCESSOR + "RWKVProcessor",
                    "a slow average that lets more through the more it remembers", """
                    {"params":{"stateSize":1,"decayMin":0.5,"decayMax":0.9,"seed":42},
                     "actions":[
                       {"name":"predict","data":{"sequence":[1,1,1,0,0]}},
                       {"name":"updateParameters","data":{"values":[0.8,0,1,0,0,0]}},
                       {"name":"predict","data":{"sequence":[1,1,1,0,0]}},
                       {"name":"resetState"},
                       {"name":"step","data":{"input":1}},
                       {"name":"step","data":{"input":0}}],
                     "mode":"sync"}"""),
            // E14.9
            new Example(PROCESSOR + "TransformerSSMHybridProcessor",
                    "0.6 of a network with memory and 0.4 of a Transformer", """
                    {"params":{"stateSpace":{"stateSize":4,"seed":151},
                       "transformer":{"temperature":1,"feedForwardScale":0.5,"feedForwardBias":0},"stateSpaceWeight":0.6},
                     "actions":[
                       {"name":"predict","data":{"sequence":[1,0.5,0,-0.5]}},
                       {"name":"resetState"}],
                     "mode":"sync"}""")
    );

    private StateSpaceExamples() {
    }
}
