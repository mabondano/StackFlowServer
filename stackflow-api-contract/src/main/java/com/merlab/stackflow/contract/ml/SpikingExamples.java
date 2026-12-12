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

/** The requests of {@link AlgorithmExamples} for neuromorphic networks: neurons that talk with spikes (E27). */
final class SpikingExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E27.1
            new Example(ML + "LIFNeuronProcessor",
                    "a neuron that leaks and fires at 1: with 0.5 each step it fires on the third", """
                    {"params":{"leak":0.9,"threshold":1,"resetPotential":0},
                     "actions":[
                       {"name":"simulate","data":{"inputSequence":[0.5,0.5,0.5,0,0.5]}},
                       {"name":"initialState"},
                       {"name":"simulateStateful","data":{"inputSequence":[0.5,0.5],
                         "initialState":{"membranePotential":0.2,"refractoryRemaining":0}}},
                       {"name":"firingRate","data":{"simulation":{"membrane":[0.5,0,0.5],"spikes":[0,1,0]}}},
                       {"name":"spikeCount","data":{"simulation":{"membrane":[0.5,0,0.5],"spikes":[0,1,0]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "LIFNeuronProcessor gain",
                    "with gain 2 it fires every other step: after each spike it rests 1 step", """
                    {"params":{"leak":0.9,"threshold":1,"resetPotential":0,"restingPotential":0,"inputGain":2,
                      "refractorySteps":1},
                     "actions":[
                       {"name":"simulate","data":{"inputSequence":[0.5,0.5,0.5,0,0.5]}}],
                     "mode":"sync"}"""),
            // E27.2
            new Example(ML + "SpikingNeuralNetworkProcessor",
                    "2 neurons; fitReadout learns which one fires more, and predict tells the class", """
                    {"params":{"weights":[[1.2,0],[0,1.2]],"leak":0.9,"threshold":1,"resetPotential":0},
                     "actions":[
                       {"name":"simulate","data":{"inputSequence":[[1,0],[1,0],[1,0],[0,1]]}},
                       {"name":"zeroState"},
                       {"name":"simulateStateful","data":{"inputSequence":[[1,0],[1,0],[1,0],[0,1]],
                         "initialState":{"membrane":[0.5,0],"previousSpikes":[0,0],"refractory":[0,0]}}},
                       {"name":"firingRates","data":{"simulation":{"membrane":[[0,0]],"spikes":[[1,0]]}}},
                       {"name":"fitReadout","data":{"sequences":[[[1,0],[1,0],[1,0],[0,1]],[[0,1],[0,1],[0,1],[1,0]]],
                         "labels":[0,1],"classCount":2,"epochs":100,"learningRate":0.5}},
                       {"name":"predict","data":{"sequence":[[1,0],[1,0],[1,0],[0,1]],"model":{"weights":[[1,-1],
                         [-1,1]],"bias":[0,0]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "SpikingNeuralNetworkProcessor recurrent",
                    "the neurons also feed each other, and rest 1 step after a spike", """
                    {"params":{"weights":[[1.2,0],[0,1.2]],"recurrentWeights":[[0,0.5],[0.5,0]],"leak":0.9,
                      "threshold":1,"resetPotential":0,"refractorySteps":1},
                     "actions":[
                       {"name":"simulate","data":{"inputSequence":[[1,0],[1,0],[1,0],[0,1]]}}],
                     "mode":"sync"}"""),
            // E27.3
            new Example(ML + "IzhikevichNetworkProcessor",
                    "the Izhikevich model: the potential rises from -65 until it fires at the fifth step", """
                    {"params":{"inputWeights":[[1]],"recurrentWeights":[[0]],"a":0.02,"b":0.2,"c":-65,"d":8},
                     "actions":[
                       {"name":"simulate","data":{"inputs":[[10],[10],[10],[10],[10]]}},
                       {"name":"initialState"},
                       {"name":"simulateStateful","data":{"inputs":[[10],[10]],"initialState":{"potential":[-60],
                         "recovery":[-12]}}}],
                     "mode":"sync"}"""),
            new Example(ML + "IzhikevichNetworkProcessor start",
                    "the same, starting at another potential", """
                    {"params":{"inputWeights":[[1]],"recurrentWeights":[[0]],"a":0.02,"b":0.2,"c":-65,"d":8,
                      "initialPotential":-70,"initialRecovery":-14},
                     "actions":[
                       {"name":"initialState"}],
                     "mode":"sync"}"""),
            // E27.4
            new Example(ML + "STDPProcessor",
                    "a spike before the answer strengthens the link; one after it weakens the link", """
                    {"params":{"potentiationRate":0.1,"depressionRate":0.12,"potentiationTau":20,"depressionTau":20,
                      "minimumWeight":0,"maximumWeight":1},
                     "actions":[
                       {"name":"weightChange","data":{"initialWeight":0.5,"preSpikeTimes":[10],"postSpikeTimes":[15]}},
                       {"name":"updateWeight","data":{"initialWeight":0.5,"preSpikeTimes":[10],"postSpikeTimes":[15]}},
                       {"name":"updateWeight","data":{"initialWeight":0.5,"preSpikeTimes":[15],"postSpikeTimes":[10]}},
                       {"name":"updateWeights","data":{"initialWeights":[[0.5]],"preSpikeTrain":[[1],[0],[0]],
                         "postSpikeTrain":[[0],[1],[0]],"timeStep":1}}],
                     "mode":"sync"}"""),
            // E27.5
            new Example(ML + "SurrogateGradientProcessor",
                    "a spike has no slope, so training uses a soft one: highest at the threshold", """
                    {"params":{"threshold":1,"slope":5},
                     "actions":[
                       {"name":"spike","data":{"membranePotential":1.2}},
                       {"name":"gradient","data":{"membranePotential":1}},
                       {"name":"gradients","data":{"membranePotentials":[0,0.8,1,1.2]}}],
                     "mode":"sync"}"""),
            // E27.6
            new Example(ML + "LiquidStateMachineProcessor",
                    "a pool of spiking neurons; only the readout is trained (ridge regression)", """
                    {"params":{"inputWeights":[[1.2,0],[0,1.2]],"recurrentWeights":[[0,0.3],[0.3,0]],"leak":0.9,
                      "threshold":1,"resetPotential":0},
                     "actions":[
                       {"name":"simulate","data":{"inputSequence":[[1,0],[1,0],[1,0],[0,1]]}},
                       {"name":"initialState"},
                       {"name":"simulateStateful","data":{"inputSequence":[[1,0],[1,0],[1,0],[0,1]],
                         "initialState":{"membrane":[0,0],"previousSpikes":[0,0]}}},
                       {"name":"trainReadout","data":{"inputSequences":[[[1,0],[1,0],[1,0],[0,1]],[[0,1],[0,1],[0,1],
                         [1,0]]],"targets":[[1],[0]],"ridge":0.01}},
                       {"name":"predict","data":{"inputSequence":[[1,0],[1,0],[1,0],[0,1]],"readoutWeights":[[0.5,0.5,0]]}}],
                     "mode":"sync"}""")
    );

    private SpikingExamples() {
    }
}
