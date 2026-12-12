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
                     "mode":"sync"}""")
    );

    private SpikingExamples() {
    }
}
