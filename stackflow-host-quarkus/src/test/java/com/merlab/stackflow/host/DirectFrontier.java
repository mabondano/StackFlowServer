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

import com.merlab.signals.ml.DeepEquilibriumProcessor;
import com.merlab.signals.ml.DifferentiableProgramProcessor;
import com.merlab.signals.ml.GaussianNeuralRepresentationProcessor;
import com.merlab.signals.ml.ImplicitNeuralRepresentationProcessor;
import com.merlab.signals.ml.LiquidNeuralNetworkProcessor;
import com.merlab.signals.ml.LiquidNeuralODEProcessor;
import com.merlab.signals.ml.LiquidTimeConstantNetworkProcessor;
import com.merlab.signals.ml.NeuralAlgorithmicReasoningProcessor;
import com.merlab.signals.ml.NeuralCellularAutomataProcessor;
import com.merlab.signals.ml.NeuralFieldProcessor;
import com.merlab.signals.ml.NeuralRadianceFieldProcessor;
import com.merlab.signals.ml.NeuralSymbolicReasoningProcessor;
import com.merlab.signals.ml.NeuroSymbolicNetworkProcessor;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} for the newest architectures of MerLabCore (E31). */
final class DirectFrontier {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.NeuralCellularAutomataProcessor",
            "com.merlab.signals.ml.ImplicitNeuralRepresentationProcessor",
            "com.merlab.signals.ml.NeuralRadianceFieldProcessor",
            "com.merlab.signals.ml.GaussianNeuralRepresentationProcessor",
            "com.merlab.signals.ml.NeuralFieldProcessor",
            "com.merlab.signals.ml.LiquidNeuralNetworkProcessor",
            "com.merlab.signals.ml.LiquidTimeConstantNetworkProcessor",
            "com.merlab.signals.ml.LiquidNeuralODEProcessor",
            "com.merlab.signals.ml.NeuralAlgorithmicReasoningProcessor",
            "com.merlab.signals.ml.NeuroSymbolicNetworkProcessor",
            "com.merlab.signals.ml.NeuralSymbolicReasoningProcessor",
            "com.merlab.signals.ml.DifferentiableProgramProcessor",
            "com.merlab.signals.ml.DeepEquilibriumProcessor");

    private DirectFrontier() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E31.1
        calls.put("com.merlab.signals.ml.NeuralCellularAutomataProcessor", () -> {
            NeuralCellularAutomataProcessor model = new NeuralCellularAutomataProcessor(0.5, 0, 0.5, 0,
                    NeuralCellularAutomataProcessor.Boundary.WRAP);
            return results(model.step(v(0, 1, 0, 0)), model.evolve(v(0, 1, 0, 0), 2));
        });
        // E31.2
        calls.put("com.merlab.signals.ml.ImplicitNeuralRepresentationProcessor", () -> {
            ImplicitNeuralRepresentationProcessor model = new ImplicitNeuralRepresentationProcessor(v(1, -1), v(0, 0),
                    v(1, 0.5), 0);
            return results(model.evaluate(0.5), model.evaluate(List.of(0.0, 0.5, 1.0)));
        });
        // E31.3
        calls.put("com.merlab.signals.ml.NeuralRadianceFieldProcessor", () -> {
            NeuralRadianceFieldProcessor model = new NeuralRadianceFieldProcessor(new double[][] {{1, 0, 0}, {0, 1, 0}},
                    v(0, 0), v(1, 1), 0,
                    new double[][] {{1, 0}, {0, 1}, {0.5, 0.5}}, v(0, 0, 0), 0.5);
            return results(model.sample(v(1, 0, 0)), model.renderRay(List.of(v(0, 0, 0), v(1, 0, 0), v(1, 1, 0))));
        });
        // E31.4
        calls.put("com.merlab.signals.ml.GaussianNeuralRepresentationProcessor", () -> {
            GaussianNeuralRepresentationProcessor model = new GaussianNeuralRepresentationProcessor(new double[][] {{0,
                    0, 0}, {1, 1, 1}},
                    new double[][] {{1, 1, 1}, {0.5, 0.5, 0.5}}, new double[][] {{1, 0, 0}, {0, 0, 1}}, v(1, 0.5));
            return results(model.evaluate(v(0, 0, 0)), model.compose(List.of(v(0, 0, 0), v(1, 1, 1))));
        });
        // E31.5
        calls.put("com.merlab.signals.ml.NeuralFieldProcessor", () -> {
            NeuralFieldProcessor model = new NeuralFieldProcessor(new double[][] {{1, 0}, {0, 1}}, v(1, 0.5), v(0, 0), 0);
            return results(model.evaluate(v(0.5, 1)), model.evaluate(List.of(v(0, 0), v(0.5, 1))), model.gradient(v(0.5,
                    1)));
        });
        // E31.6
        calls.put("com.merlab.signals.ml.LiquidNeuralNetworkProcessor", () -> {
            LiquidNeuralNetworkProcessor model = new LiquidNeuralNetworkProcessor(new double[][] {{1}, {0.5}},
                    new double[][] {{0, 0.1}, {0.1, 0}}, v(0, 0), v(1, 2));
            return results(model.simulate(new double[][] {{1}, {0}, {1}}), model.simulateStateful(new double[][] {{1},
                    {0}}, v(0.5, 0)));
        });
        // E31.7
        calls.put("com.merlab.signals.ml.LiquidTimeConstantNetworkProcessor", () -> {
            LiquidTimeConstantNetworkProcessor model = new LiquidTimeConstantNetworkProcessor(new double[][] {{1},
                    {0.5}}, new double[][] {{0, 0.1}, {0.1, 0}}, v(0, 0), v(1, 2), 0.1);
            return results(model.simulate(new double[][] {{1}, {0}, {1}}), model.simulateStateful(new double[][] {{1},
                    {0}}, v(0.5, 0)));
        });
        // E31.8
        calls.put("com.merlab.signals.ml.LiquidNeuralODEProcessor", () -> {
            LiquidNeuralODEProcessor model = new LiquidNeuralODEProcessor(new double[][] {{1}, {0.5}},
                    new double[][] {{0, 0.1}, {0.1, 0}}, v(0, 0), v(1, 2), 0.1, 4,
                    LiquidNeuralODEProcessor.IntegrationMethod.RK4);
            return results(model.simulate(new double[][] {{1}, {0}}, v(0, 0)), model.finalState(new double[][] {{1},
                    {0}}, v(0, 0)));
        });
        // E31.9
        calls.put("com.merlab.signals.ml.NeuralAlgorithmicReasoningProcessor", () -> {
            NeuralAlgorithmicReasoningProcessor model = new NeuralAlgorithmicReasoningProcessor(new double[][] {{1}, {0}},
                    new double[][] {{0, 0}, {1, 0}}, new double[][] {{0, 1}}, v(0, 0), v(0));
            return results((Object) model.run(new double[][] {{1}, {0.5}, {0}}, v(0, 0)),
                    (Object) model.run(new double[][] {{1}, {0.5}}));
        });
        // E31.10
        calls.put("com.merlab.signals.ml.NeuroSymbolicNetworkProcessor", () -> {
            NeuroSymbolicNetworkProcessor model = new NeuroSymbolicNetworkProcessor(new double[][] {{1, 0}, {0, 1}}, v(0, 0),
                    List.of(new NeuroSymbolicNetworkProcessor.Rule(new int[] {1}, 0.5, 1, 2)));
            return results(model.classify(v(0.8, 0.6)), model.classify(v(0.8, 0.2)));
        });
        // E31.11
        calls.put("com.merlab.signals.ml.NeuralSymbolicReasoningProcessor", () -> {
            NeuralSymbolicReasoningProcessor model = new NeuralSymbolicReasoningProcessor(3, 0.5,
                    List.of(new NeuralSymbolicReasoningProcessor.Rule(new int[] {0, 1}, 2)));
            return results(model.reason(v(0.9, 0.7, 0), new boolean[3]), model.reason(v(0.9, 0.2, 0), new boolean[3]));
        });
        // E31.12
        calls.put("com.merlab.signals.ml.DifferentiableProgramProcessor", () -> {
            DifferentiableProgramProcessor model = new DifferentiableProgramProcessor(2,
                    List.of(DifferentiableProgramProcessor.Instruction.input(0),
                    DifferentiableProgramProcessor.Instruction.input(1),
                            DifferentiableProgramProcessor.Instruction.multiply(0, 1),
                    DifferentiableProgramProcessor.Instruction.constant(1),
                            DifferentiableProgramProcessor.Instruction.add(2, 3),
                    DifferentiableProgramProcessor.Instruction.tanh(4)));
            return results(model.evaluate(v(0.5, 1)), model.gradient(v(0.5, 1)));
        });
        // E31.13
        calls.put("com.merlab.signals.ml.DeepEquilibriumProcessor", () -> {
            DeepEquilibriumProcessor model = new DeepEquilibriumProcessor(2, 1, 0.000001, 100,
                    (state, input) -> new double[] {state[0] * 0.5 + input[0], state[1] * 0.5 + input[1]});
            return results(model.solve(v(1, 2), v(0, 0)));
        });
    }

    private static double[] v(double... values) {
        return values;
    }
}
