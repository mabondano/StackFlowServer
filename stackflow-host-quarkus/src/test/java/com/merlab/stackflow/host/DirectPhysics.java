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
package com.merlab.stackflow.host;

import static com.merlab.stackflow.host.DirectAlgorithms.results;
import static com.merlab.stackflow.host.DirectAlgorithms.signal;

import com.merlab.signals.core.Signal;
import com.merlab.signals.ml.DeepONetProcessor;
import com.merlab.signals.ml.FourierNeuralOperatorProcessor;
import com.merlab.signals.ml.HamiltonianNeuralNetworkProcessor;
import com.merlab.signals.ml.LagrangianNeuralNetworkProcessor;
import com.merlab.signals.ml.NeuralCDEProcessor;
import com.merlab.signals.ml.NeuralODEProcessor;
import com.merlab.signals.ml.NeuralODETrainer;
import com.merlab.signals.ml.PhysicsInformedOperatorProcessor;
import com.merlab.signals.ml.PhysicsResidualProcessor;
import com.merlab.signals.ml.PointNetProcessor.FeatureActivation;
import com.merlab.signals.ml.PointwiseFunctionOperatorProcessor;
import com.merlab.signals.ml.SymplecticNeuralNetworkProcessor;
import com.merlab.signals.nn.processor.ActivationFunctions;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with science and physics (E26). */
final class DirectPhysics {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.NeuralODEProcessor",
            "com.merlab.signals.ml.NeuralODETrainer",
            "com.merlab.signals.ml.NeuralCDEProcessor",
            "com.merlab.signals.ml.HamiltonianNeuralNetworkProcessor",
            "com.merlab.signals.ml.LagrangianNeuralNetworkProcessor",
            "com.merlab.signals.ml.SymplecticNeuralNetworkProcessor",
            "com.merlab.signals.ml.DeepONetProcessor",
            "com.merlab.signals.ml.FourierNeuralOperatorProcessor",
            "com.merlab.signals.ml.PhysicsResidualProcessor",
            "com.merlab.signals.ml.PointwiseFunctionOperatorProcessor",
            "com.merlab.signals.ml.PhysicsInformedOperatorProcessor");

    private static final List<NeuralODETrainer.TrajectorySample> ODE_SAMPLES =
            List.of(new NeuralODETrainer.TrajectorySample(v(1), 0, new double[][] {{1}, {0.75}, {0.5625}}));

    /** The formula x1 x2 x0 * + x3 x0 * x0 * +: p0 + p1 t + p2 t t. */
    private static final PhysicsResidualProcessor.ParametricSolution POLYNOMIAL =
            (time, parameters) -> parameters[0] + parameters[1] * time + parameters[2] * time * time;

    private DirectPhysics() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E26.1
        calls.put("com.merlab.signals.ml.NeuralODEProcessor classes", () -> {
            NeuralODEProcessor model = new NeuralODEProcessor(1, 0.5, 4, dynamics());
            return results(model.integrate(v(1)), model.integrate(v(1), 0), model.finalState(v(1), 0), model.solve(v(1), 0),
                    DirectGraphNetwork.model(dynamics()));
        });
        calls.put("com.merlab.signals.ml.NeuralODETrainer", () -> {
            NeuralODETrainer.TrainingResult result = new NeuralODETrainer(100, 0.1, 0.0001).train(0.5, 2,
                    NeuralODEProcessor.IntegrationMethod.EULER, ActivationFunctions.IDENTITY::apply,
                            new double[][] {{0}}, v(0), ODE_SAMPLES);
            return results(Map.of("model", DirectGraphNetwork.model(result.model()), "weights", result.weights(),
                    "bias", result.bias(),
                    "loss", result.loss(), "epochs", result.epochs()),
                    NeuralODETrainer.meanSquaredError(new NeuralODEProcessor(1, 0.5, 2, dynamics()), ODE_SAMPLES));
        });
        // E26.2
        calls.put("com.merlab.signals.ml.NeuralCDEProcessor", () -> {
            NeuralCDEProcessor model = new NeuralCDEProcessor(1, 1, field(), NeuralCDEProcessor.IntegrationMethod.EULER);
            double[][] control = {{0}, {1}, {3}};
            return results(model.solve(v(1), v(0, 1, 2), control), model.finalState(v(1), v(0, 1, 2), control), null);
        });
        // E26.3
        calls.put("com.merlab.signals.ml.HamiltonianNeuralNetworkProcessor", () -> {
            HamiltonianNeuralNetworkProcessor model = new HamiltonianNeuralNetworkProcessor(1, 0.1, 5, 0.0001,
                    HamiltonianNeuralNetworkProcessor.quadraticHamiltonian(1, 1));
            return results(model.energy(v(1), v(0)), model.derivative(v(1), v(0)), model.integrate(v(1), v(0)),
                    model.maximumEnergyDrift(new HamiltonianNeuralNetworkProcessor.PhaseTrajectory(new double[][] {{1},
                            {0.9}},
                            new double[][] {{0}, {-0.1}}, v(0.5, 0.41), 0.1)), null, null);
        });
        calls.put("com.merlab.signals.ml.HamiltonianNeuralNetworkProcessor neural",
                () -> results(new HamiltonianNeuralNetworkProcessor(1, 0.1, 5, 0.0001,
                HamiltonianNeuralNetworkProcessor.neuralHamiltonian(
                new double[][] {{1, 0}, {0, 1}}, v(0, 0), v(0.5, 0.5), 0, ActivationFunctions.TANH::apply)).energy(v(1),
                        v(0))));
        // E26.4
        calls.put("com.merlab.signals.ml.LagrangianNeuralNetworkProcessor", () -> {
            LagrangianNeuralNetworkProcessor model = new LagrangianNeuralNetworkProcessor(1, 0.1, 5, 0.0001,
                    LagrangianNeuralNetworkProcessor.mechanicalLagrangian(1, 1));
            return results(model.lagrangianValue(v(1), v(0)), model.mechanicalEnergy(v(1), v(0)),
                    model.acceleration(v(1), v(0)),
                    model.integrate(v(1), v(0)),
                            model.maximumEnergyDrift(new LagrangianNeuralNetworkProcessor.LagrangianTrajectory(
                            new double[][] {{1}, {0.9}}, new double[][] {{0}, {-0.1}}, v(0.5, 0.41), 0.1)), null, null);
        });
        // E26.5
        calls.put("com.merlab.signals.ml.SymplecticNeuralNetworkProcessor", () -> {
            SymplecticNeuralNetworkProcessor model = new SymplecticNeuralNetworkProcessor(1, 2, 0.1, 0.0001,
                    SymplecticNeuralNetworkProcessor.quadraticPotential(0.5),
                            SymplecticNeuralNetworkProcessor.quadraticPotential(0.5));
            return results(model.forward(v(1), v(0)), model.energy(v(1), v(0)), model.symplecticError(v(1), v(0)),
                    model.rollout(v(1), v(0), 3), null, null);
        });
        // E26.6
        calls.put("com.merlab.signals.ml.DeepONetProcessor", () -> {
            DeepONetProcessor model = new DeepONetProcessor(new double[][] {{1, 0}, {0, 1}}, v(0, 0),
                    new double[][] {{1}, {1}}, v(0, 0), 0,
                    FeatureActivation.IDENTITY);
            List<DeepONetProcessor.OperatorSample> samples = List.of(new DeepONetProcessor.OperatorSample(signal(1, 2),
                    signal(1), 4),
                    new DeepONetProcessor.OperatorSample(signal(2, 0), signal(1), 2));
            return results(model.predict(signal(1, 2), signal(0.5)), model.predict(signal(1, 2), List.of(signal(0),
                    signal(0.5), signal(1))),
                    model.meanSquaredError(samples), null, model.fit(samples, 200, 0.05).meanSquaredError(samples));
        });
        calls.put("com.merlab.signals.ml.DeepONetProcessor random", () -> results(DeepONetProcessor.randomModel(2, 1, 3,
                7, 0.5, FeatureActivation.RELU).predict(signal(1, 2), signal(0.5))));
        // E26.7
        calls.put("com.merlab.signals.ml.FourierNeuralOperatorProcessor", () -> {
            FourierNeuralOperatorProcessor model = new FourierNeuralOperatorProcessor(v(1, 0.5), v(0, 0), 0.5, 0,
                    FeatureActivation.IDENTITY);
            List<FourierNeuralOperatorProcessor.OperatorPair> pairs = List.of(
                    new FourierNeuralOperatorProcessor.OperatorPair(signal(1, 0, -1, 0), signal(2, 0, -2, 0)));
            return results(model.forward(signal(1, 0, -1, 0)), model.forwardSteps(signal(1, 0, -1, 0), 2),
                    model.meanSquaredError(pairs),
                    null, model.fit(pairs, 200, 0.05).meanSquaredError(pairs));
        });
        calls.put("com.merlab.signals.ml.FourierNeuralOperatorProcessor random",
                () -> results(FourierNeuralOperatorProcessor.randomModel(2, 7, 0.5, 0.5, 0,
                FeatureActivation.IDENTITY).forward(signal(1, 0, -1, 0))));
        // E26.8
        calls.put("com.merlab.signals.ml.PhysicsResidualProcessor", () -> {
            PhysicsResidualProcessor model = new PhysicsResidualProcessor((time, state) -> state * -1);
            List<PhysicsResidualProcessor.BoundaryCondition> start =
                    List.of(new PhysicsResidualProcessor.BoundaryCondition(0, 1, 1));
            return results(model.residuals(v(0, 1), v(1, 0.5)), model.predict(POLYNOMIAL, v(1, -1, 0.5), v(0, 0.5, 1)),
                    model.physicsLoss(POLYNOMIAL, v(1, -1, 0.5), v(0, 0.5, 1), start, 0.001),
                    model.train(POLYNOMIAL, v(0, 0, 0), v(0, 0.25, 0.5, 0.75, 1), start, 500, 0.1, 0.001, 0.001));
        });
        // E26.9
        calls.put("com.merlab.signals.ml.PointwiseFunctionOperatorProcessor", () -> {
            PointwiseFunctionOperatorProcessor model = new PointwiseFunctionOperatorProcessor(v(2, 2), v(0, 1));
            List<PointwiseFunctionOperatorProcessor.OperatorPair> pairs = List.of(
                    new PointwiseFunctionOperatorProcessor.OperatorPair(signal(1, 2), signal(3, 5)),
                    new PointwiseFunctionOperatorProcessor.OperatorPair(signal(0, 1), signal(1, 3)));
            return results(model.apply(signal(1, 2)), model.applySteps(signal(1, 2), 2), model.meanSquaredError(pairs), null,
                    model.fit(pairs, 200, 0.05).apply(signal(1, 2)));
        });
        calls.put("com.merlab.signals.ml.PointwiseFunctionOperatorProcessor kernel",
                () -> results(new PointwiseFunctionOperatorProcessor(new double[][] {{1, 0}, {0, 1}}, v(0, 0),
                FeatureActivation.RELU).apply(signal(1, -2))));
        calls.put("com.merlab.signals.ml.PointwiseFunctionOperatorProcessor random",
                () -> results(PointwiseFunctionOperatorProcessor.randomModel(2, 2, 7, 0.5,
                FeatureActivation.RELU).apply(signal(1, 2))));
        calls.put("com.merlab.signals.ml.PhysicsInformedOperatorProcessor", () -> {
            PhysicsInformedOperatorProcessor model = new PhysicsInformedOperatorProcessor(
                    input -> new Signal(input.getValues().stream().map(value -> value * 2).toList()),
                    new PhysicsResidualProcessor((time, state) -> state * -1));
            return results(model.predict(signal(1, 0.5)), model.evaluate(v(0, 1), signal(1, 0.5)));
        });
    }

    private static NeuralODEProcessor.ParametricDynamics dynamics() {
        return NeuralODEProcessor.neuralDynamics(new double[][] {{-0.5}}, v(0), ActivationFunctions.IDENTITY::apply);
    }

    private static NeuralCDEProcessor.VectorField field() {
        return NeuralCDEProcessor.neuralVectorField(new double[][][] {{{0.5}}}, new double[][] {{0}},
                ActivationFunctions.IDENTITY::apply);
    }

    private static double[] v(double... values) {
        return values;
    }
}
