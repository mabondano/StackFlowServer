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

/**
 * The requests of {@link AlgorithmExamples} for science and physics (E26). An equation written as a formula in RPN (DA-012):
 * for {@code dynamics} x0 is the time and x1 the state; for {@code solution} x0 is the time and x1, x2, ... the parameters.
 */
final class PhysicsExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E26.1
            new Example(ML + "NeuralODEProcessor classes",
                    "dy/dt = -0.5 y, in 4 steps of 0.5: y falls from 1 to about 0.32", """
                    {"params":{"dimension":1,"stepSize":0.5,"steps":4,
                      "dynamics":{"class":"NeuralODEProcessor.neuralDynamics","weights":[[-0.5]],"bias":[0],
                      "activation":"identity"}},
                     "actions":[
                       {"name":"integrate","data":{"initialState":[1]}},
                       {"name":"integrate","data":{"initialState":[1],"initialTime":0}},
                       {"name":"finalState","data":{"initialState":[1],"initialTime":0}},
                       {"name":"solve","data":{"initialState":[1],"initialTime":0}},
                       {"name":"neuralDynamics","data":{"weights":[[-0.5]],"bias":[0],"activation":"identity"}}],
                     "mode":"sync"}"""),
            new Example(ML + "NeuralODETrainer",
                    "it learns the equation from the path 1, 0.75, 0.5625; meanSquaredError measures a model", """
                    {"params":{"epochs":100,"learningRate":0.1,"gradientStep":0.0001},
                     "actions":[
                       {"name":"train","data":{"stepSize":0.5,"steps":2,"method":"EULER","activation":"identity",
                         "initialWeights":[[0]],"initialBias":[0],"samples":[{"initialState":[1],"initialTime":0,
                         "targetStates":[[1],[0.75],[0.5625]]}]}},
                       {"name":"meanSquaredError","data":{"model":{"dimension":1,"stepSize":0.5,"steps":2,
                         "dynamics":{"class":"NeuralODEProcessor.neuralDynamics","weights":[[-0.5]],"bias":[0],
                         "activation":"identity"}},"samples":[{"initialState":[1],"initialTime":0,"targetStates":[[1],
                         [0.75],[0.5625]]}]}}],
                     "mode":"sync"}"""),
            // E26.2
            new Example(ML + "NeuralCDEProcessor",
                    "an equation steered by a control path: the state grows with each change of the control", """
                    {"params":{"hiddenDimension":1,"controlDimension":1,
                      "vectorField":{"class":"NeuralCDEProcessor.neuralVectorField","weights":[[[0.5]]],"bias":[[0]],
                      "activation":"identity"},"method":"EULER"},
                     "actions":[
                       {"name":"solve","data":{"initialState":[1],"times":[0,1,2],"controlPath":[[0],[1],[3]]}},
                       {"name":"finalState","data":{"initialState":[1],"times":[0,1,2],"controlPath":[[0],[1],[3]]}},
                       {"name":"neuralVectorField","data":{"weights":[[[0.5]]],"bias":[[0]],"activation":"identity"}}],
                     "mode":"sync"}"""),
            // E26.3
            new Example(ML + "HamiltonianNeuralNetworkProcessor",
                    "a spring: the energy stays almost the same while it swings", """
                    {"params":{"degreesOfFreedom":1,"timeStep":0.1,"steps":5,"gradientStep":0.0001,
                      "hamiltonian":{"class":"HamiltonianNeuralNetworkProcessor.quadraticHamiltonian","mass":1,
                      "springConstant":1}},
                     "actions":[
                       {"name":"energy","data":{"position":[1],"momentum":[0]}},
                       {"name":"derivative","data":{"position":[1],"momentum":[0]}},
                       {"name":"integrate","data":{"initialPosition":[1],"initialMomentum":[0]}},
                       {"name":"maximumEnergyDrift","data":{"trajectory":{"positions":[[1],[0.9]],"momenta":[[0],
                         [-0.1]],"energies":[0.5,0.41],"timeStep":0.1}}},
                       {"name":"quadraticHamiltonian","data":{"mass":1,"springConstant":1}},
                       {"name":"neuralHamiltonian","data":{"weights":[[1,0],[0,1]],"bias":[0,0],
                         "outputWeights":[0.5,0.5],"outputBias":0,"activation":"tanh"}}],
                     "mode":"sync"}"""),
            new Example(ML + "HamiltonianNeuralNetworkProcessor neural",
                    "the energy given by a small network", """
                    {"params":{"degreesOfFreedom":1,"timeStep":0.1,"steps":5,"gradientStep":0.0001,
                      "hamiltonian":{"class":"HamiltonianNeuralNetworkProcessor.neuralHamiltonian","weights":[[1,0],
                      [0,1]],"bias":[0,0],"outputWeights":[0.5,0.5],"outputBias":0,"activation":"tanh"}},
                     "actions":[
                       {"name":"energy","data":{"position":[1],"momentum":[0]}}],
                     "mode":"sync"}"""),
            // E26.4
            new Example(ML + "LagrangianNeuralNetworkProcessor",
                    "the same spring, from its position and velocity", """
                    {"params":{"degreesOfFreedom":1,"timeStep":0.1,"steps":5,"derivativeStep":0.0001,
                      "lagrangian":{"class":"LagrangianNeuralNetworkProcessor.mechanicalLagrangian","mass":1,
                      "springConstant":1}},
                     "actions":[
                       {"name":"lagrangianValue","data":{"position":[1],"velocity":[0]}},
                       {"name":"mechanicalEnergy","data":{"position":[1],"velocity":[0]}},
                       {"name":"acceleration","data":{"position":[1],"velocity":[0]}},
                       {"name":"integrate","data":{"initialPosition":[1],"initialVelocity":[0]}},
                       {"name":"maximumEnergyDrift","data":{"trajectory":{"positions":[[1],[0.9]],"velocities":[[0],
                         [-0.1]],"energies":[0.5,0.41],"timeStep":0.1}}},
                       {"name":"mechanicalLagrangian","data":{"mass":1,"springConstant":1}},
                       {"name":"neuralLagrangian","data":{"weights":[[1,0],[0,1]],"bias":[0,0],
                         "outputWeights":[0.5,-0.5],"outputBias":0,"activation":"identity"}}],
                     "mode":"sync"}"""),
            // E26.5
            new Example(ML + "SymplecticNeuralNetworkProcessor",
                    "steps that keep the area in phase space: symplecticError is almost 0", """
                    {"params":{"degreesOfFreedom":1,"layerCount":2,"timeStep":0.1,"gradientStep":0.0001,
                      "kineticPotential":{"class":"SymplecticNeuralNetworkProcessor.quadraticPotential",
                      "coefficient":0.5},
                      "positionPotential":{"class":"SymplecticNeuralNetworkProcessor.quadraticPotential","coefficient":0.5}},
                     "actions":[
                       {"name":"forward","data":{"position":[1],"momentum":[0]}},
                       {"name":"energy","data":{"position":[1],"momentum":[0]}},
                       {"name":"symplecticError","data":{"position":[1],"momentum":[0]}},
                       {"name":"rollout","data":{"initialPosition":[1],"initialMomentum":[0],"steps":3}},
                       {"name":"quadraticPotential","data":{"coefficient":0.5}},
                       {"name":"neuralPotential","data":{"weights":[[1]],"bias":[0],"outputWeights":[0.5],
                         "outputBias":0,"activation":"tanh"}}],
                     "mode":"sync"}"""),
            // E26.6
            new Example(ML + "DeepONetProcessor",
                    "an operator: from samples of a function and a point it gives a value; fit learns from examples", """
                    {"params":{"branchWeights":[[1,0],[0,1]],"branchBias":[0,0],"trunkWeights":[[1],[1]],
                      "trunkBias":[0,0],"outputBias":0,"activation":"IDENTITY"},
                     "actions":[
                       {"name":"predict","data":{"functionSamples":[1,2],"coordinate":[0.5]}},
                       {"name":"predict","data":{"functionSamples":[1,2],"coordinates":[[0],[0.5],[1]]}},
                       {"name":"meanSquaredError","data":{"samples":[{"functionSamples":[1,2],"coordinate":[1],
                         "target":4},{"functionSamples":[2,0],"coordinate":[1],"target":2}]}},
                       {"name":"fit","data":{"samples":[{"functionSamples":[1,2],"coordinate":[1],"target":4},
                         {"functionSamples":[2,0],"coordinate":[1],"target":2}],"epochs":200,"learningRate":0.05}},
                       {"name":"meanSquaredError","data":{"samples":[{"functionSamples":[1,2],"coordinate":[1],
                         "target":4},{"functionSamples":[2,0],"coordinate":[1],"target":2}]}}],
                     "mode":"sync"}"""),
            new Example(ML + "DeepONetProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"branchInputDimension":2,"trunkInputDimension":1,"latentDimension":3,"seed":7,
                       "scale":0.5,"activation":"RELU"},
                     "actions":[
                       {"name":"predict","data":{"functionSamples":[1,2],"coordinate":[0.5]}}],
                     "mode":"sync"}"""),
            // E26.7
            new Example(ML + "FourierNeuralOperatorProcessor",
                    "it works on the frequencies of the signal; fit learns to double it", """
                    {"params":{"realWeights":[1,0.5],"imaginaryWeights":[0,0],"skipWeight":0.5,"bias":0,
                      "activation":"IDENTITY"},
                     "actions":[
                       {"name":"forward","data":{"input":[1,0,-1,0]}},
                       {"name":"forwardSteps","data":{"input":[1,0,-1,0],"steps":2}},
                       {"name":"meanSquaredError","data":{"pairs":[{"input":[1,0,-1,0],"target":[2,0,-2,0]}]}},
                       {"name":"fit","data":{"pairs":[{"input":[1,0,-1,0],"target":[2,0,-2,0]}],"epochs":200,
                         "learningRate":0.05}},
                       {"name":"meanSquaredError","data":{"pairs":[{"input":[1,0,-1,0],"target":[2,0,-2,0]}]}}],
                     "mode":"sync"}"""),
            new Example(ML + "FourierNeuralOperatorProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"modeCount":2,"seed":7,"scale":0.5,"skipWeight":0.5,"bias":0,"activation":"IDENTITY"},
                     "actions":[
                       {"name":"forward","data":{"input":[1,0,-1,0]}}],
                     "mode":"sync"}"""),
            // E26.8
            new Example(ML + "PhysicsResidualProcessor",
                    "the equation dy/dt = -y as a formula; train finds y = p0 + p1 t + p2 t² with y(0) = 1", """
                    {"params":{"dynamics":"x1 -1 *"},
                     "actions":[
                       {"name":"residuals","data":{"times":[0,1],"predictedStates":[1,0.5]}},
                       {"name":"predict","data":{"solution":"x1 x2 x0 * + x3 x0 * x0 * +","parameters":[1,-1,0.5],
                         "times":[0,0.5,1]}},
                       {"name":"physicsLoss","data":{"solution":"x1 x2 x0 * + x3 x0 * x0 * +","parameters":[1,-1,0.5],
                         "collocationTimes":[0,0.5,1],"boundaries":[{"time":0,"value":1,"weight":1}],
                         "derivativeStep":0.001}},
                       {"name":"train","data":{"solution":"x1 x2 x0 * + x3 x0 * x0 * +","initialParameters":[0,0,0],
                         "collocationTimes":[0,0.25,0.5,0.75,1],"boundaries":[{"time":0,"value":1,"weight":1}],
                         "epochs":500,"learningRate":0.1,"derivativeStep":0.001,"parameterStep":0.001}}],
                     "mode":"sync"}"""),
            // E26.9
            new Example(ML + "PointwiseFunctionOperatorProcessor",
                    "a weight and a bias for each point: 2 x and 2 x + 1; fit learns new ones", """
                    {"params":{"weights":[2,2],"biases":[0,1]},
                     "actions":[
                       {"name":"apply","data":{"input":[1,2]}},
                       {"name":"applySteps","data":{"input":[1,2],"steps":2}},
                       {"name":"meanSquaredError","data":{"pairs":[{"input":[1,2],"target":[3,5]},{"input":[0,1],
                         "target":[1,3]}]}},
                       {"name":"fit","data":{"pairs":[{"input":[1,2],"target":[3,5]},{"input":[0,1],"target":[1,3]}],
                         "epochs":200,"learningRate":0.05}},
                       {"name":"apply","data":{"input":[1,2]}}],
                     "mode":"sync"}"""),
            new Example(ML + "PointwiseFunctionOperatorProcessor kernel",
                    "with a kernel that mixes the points, and RELU", """
                    {"params":{"kernel":[[1,0],[0,1]],"biases":[0,0],"activation":"RELU"},
                     "actions":[
                       {"name":"apply","data":{"input":[1,-2]}}],
                     "mode":"sync"}"""),
            new Example(ML + "PointwiseFunctionOperatorProcessor random",
                    "the same with weights at random", """
                    {"create":"randomModel",
                     "params":{"inputWidth":2,"outputWidth":2,"seed":7,"scale":0.5,"activation":"RELU"},
                     "actions":[
                       {"name":"apply","data":{"input":[1,2]}}],
                     "mode":"sync"}"""),
            new Example(ML + "PhysicsInformedOperatorProcessor",
                    "the operator is a formula (double each value), checked against dy/dt = -y", """
                    {"params":{"operator":"x 2 *","residualProcessor":{"dynamics":"x1 -1 *"}},
                     "actions":[
                       {"name":"predict","data":{"input":[1,0.5]}},
                       {"name":"evaluate","data":{"times":[0,1],"input":[1,0.5]}}],
                     "mode":"sync"}""")
    );

    private PhysicsExamples() {
    }
}
