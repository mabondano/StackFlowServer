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

/** The requests of {@link AlgorithmExamples} for the newest architectures of MerLabCore (E31). */
final class FrontierExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E31.1
            new Example(ML + "NeuralCellularAutomataProcessor",
                    "each cell looks at its neighbours: a single 1 spreads to both sides", """
                    {"params":{"leftWeight":0.5,"centerWeight":0,"rightWeight":0.5,"bias":0,"boundary":"WRAP"},
                     "actions":[
                       {"name":"step","data":{"grid":[0,1,0,0]}},
                       {"name":"evolve","data":{"initialGrid":[0,1,0,0],"steps":2}}],
                     "mode":"sync"}"""),
            // E31.2
            new Example(ML + "ImplicitNeuralRepresentationProcessor",
                    "a signal stored as a small network: give it a position and it returns the value", """
                    {"params":{"hiddenWeights":[1,-1],"hiddenBiases":[0,0],"outputWeights":[1,0.5],"outputBias":0},
                     "actions":[
                       {"name":"evaluate","data":{"coordinate":0.5}},
                       {"name":"evaluate","data":{"coordinates":[0,0.5,1]}}],
                     "mode":"sync"}"""),
            // E31.3
            new Example(ML + "NeuralRadianceFieldProcessor",
                    "NeRF: each point in space has a density and a colour; a ray adds them up", """
                    {"params":{"hiddenWeights":[[1,0,0],[0,1,0]],"hiddenBiases":[0,0],"densityWeights":[1,1],"densityBias":0,
                       "colorWeights":[[1,0],[0,1],[0.5,0.5]],"colorBiases":[0,0,0],"stepSize":0.5},
                     "actions":[
                       {"name":"sample","data":{"point":[1,0,0]}},
                       {"name":"renderRay","data":{"points":[[0,0,0],[1,0,0],[1,1,0]]}}],
                     "mode":"sync"}"""),
            // E31.4
            new Example(ML + "GaussianNeuralRepresentationProcessor",
                    "the scene as soft coloured blobs: a red one at 0,0,0 and a blue one at 1,1,1", """
                    {"params":{"centers":[[0,0,0],[1,1,1]],"variances":[[1,1,1],[0.5,0.5,0.5]],
                       "colors":[[1,0,0],[0,0,1]],"amplitudes":[1,0.5]},
                     "actions":[
                       {"name":"evaluate","data":{"point":[0,0,0]}},
                       {"name":"compose","data":{"points":[[0,0,0],[1,1,1]]}}],
                     "mode":"sync"}"""),
            // E31.5
            new Example(ML + "NeuralFieldProcessor",
                    "a field made of waves: its value at a point, and how fast it changes there", """
                    {"params":{"frequencies":[[1,0],[0,1]],"amplitudes":[1,0.5],"phases":[0,0],"outputBias":0},
                     "actions":[
                       {"name":"evaluate","data":{"coordinates":[0.5,1]}},
                       {"name":"evaluate","data":{"coordinates":[[0,0],[0.5,1]]}},
                       {"name":"gradient","data":{"coordinates":[0.5,1]}}],
                     "mode":"sync"}"""),
            // E31.6
            new Example(ML + "LiquidNeuralNetworkProcessor",
                    "two neurons that react at their own speed; the second one is slower", """
                    {"params":{"inputWeights":[[1],[0.5]],"recurrentWeights":[[0,0.1],[0.1,0]],"biases":[0,0],
                      "timeConstants":[1,2]},
                     "actions":[
                       {"name":"simulate","data":{"inputSequence":[[1],[0],[1]]}},
                       {"name":"simulateStateful","data":{"inputSequence":[[1],[0]],"initialState":[0.5,0]}}],
                     "mode":"sync"}"""),
            // E31.7
            new Example(ML + "LiquidTimeConstantNetworkProcessor",
                    "LTC: the same, advancing in small time steps of 0.1", """
                    {"params":{"inputWeights":[[1],[0.5]],"recurrentWeights":[[0,0.1],[0.1,0]],"biases":[0,0],
                      "timeConstants":[1,2],"stepSize":0.1},
                     "actions":[
                       {"name":"simulate","data":{"inputSequence":[[1],[0],[1]]}},
                       {"name":"simulateStateful","data":{"inputSequence":[[1],[0]],"initialState":[0.5,0]}}],
                     "mode":"sync"}"""),
            // E31.8
            new Example(ML + "LiquidNeuralODEProcessor",
                    "the same as an equation solved with RK4, 4 small steps for each input", """
                    {"params":{"inputWeights":[[1],[0.5]],"recurrentWeights":[[0,0.1],[0.1,0]],"biases":[0,0],
                      "timeConstants":[1,2],
                       "stepSize":0.1,"internalSteps":4,"method":"RK4"},
                     "actions":[
                       {"name":"simulate","data":{"inputSequence":[[1],[0]],"initialState":[0,0]}},
                       {"name":"finalState","data":{"inputSequence":[[1],[0]],"initialState":[0,0]}}],
                     "mode":"sync"}"""),
            // E31.9
            new Example(ML + "NeuralAlgorithmicReasoningProcessor",
                    "a network that runs a step of an algorithm each time: here it remembers the last value", """
                    {"params":{"inputWeights":[[1],[0]],"recurrentWeights":[[0,0],[1,0]],"outputWeights":[[0,1]],
                       "hiddenBiases":[0,0],"outputBiases":[0]},
                     "actions":[
                       {"name":"run","data":{"sequence":[[1],[0.5],[0]],"initialHiddenState":[0,0]}},
                       {"name":"run","data":{"sequence":[[1],[0.5]]}}],
                     "mode":"sync"}"""),
            // E31.10
            new Example(ML + "NeuroSymbolicNetworkProcessor",
                    "a network plus a rule: if feature 1 is at least 0.5, class 1 gets a boost", """
                    {"params":{"weights":[[1,0],[0,1]],"biases":[0,0],
                       "rules":[{"requiredFeatures":[1],"minimumValue":0.5,"targetClass":1,"boost":2}]},
                     "actions":[
                       {"name":"classify","data":{"features":[0.8,0.6]}},
                       {"name":"classify","data":{"features":[0.8,0.2]}}],
                     "mode":"sync"}"""),
            // E31.11
            new Example(ML + "NeuralSymbolicReasoningProcessor",
                    "the network sees facts 0 and 1; the rule 0 and 1 give 2 then makes fact 2 true", """
                    {"params":{"propositionCount":3,"activationThreshold":0.5,"rules":[{"premises":[0,1],"conclusion":2}]},
                     "actions":[
                       {"name":"reason","data":{"neuralEvidence":[0.9,0.7,0],"initialFacts":[false,false,false]}},
                       {"name":"reason","data":{"neuralEvidence":[0.9,0.2,0],"initialFacts":[false,false,false]}}],
                     "mode":"sync"}"""),
            // E31.12
            new Example(ML + "DifferentiableProgramProcessor",
                    "a small program, tanh(a * b + 1), with its exact gradient", """
                    {"params":{"inputSize":2,
                       "program":[
                         {"class":"DifferentiableProgramProcessor.Instruction.input","index":0},
                         {"class":"DifferentiableProgramProcessor.Instruction.input","index":1},
                         {"class":"DifferentiableProgramProcessor.Instruction.multiply","left":0,"right":1},
                         {"class":"DifferentiableProgramProcessor.Instruction.constant","value":1},
                         {"class":"DifferentiableProgramProcessor.Instruction.add","left":2,"right":3},
                         {"class":"DifferentiableProgramProcessor.Instruction.tanh","operand":4}]},
                     "actions":[
                       {"name":"evaluate","data":{"inputs":[0.5,1]}},
                       {"name":"gradient","data":{"inputs":[0.5,1]}}],
                     "mode":"sync"}"""),
            // E31.13
            new Example(ML + "DeepEquilibriumProcessor",
                    "it repeats state = 0.5 state + input until nothing changes: the state ends at 2 times the input", """
                    {"params":{"dimension":2,"damping":1,"tolerance":0.000001,"maxIterations":100,
                       "function":"x0 0.5 * x2 + x1 0.5 * x3 +"},
                     "actions":[
                       {"name":"solve","data":{"input":[1,2],"initialState":[0,0]}}],
                     "mode":"sync"}""")
    );

    private FrontierExamples() {
    }
}
