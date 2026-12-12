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

import com.merlab.signals.ml.IzhikevichNetworkProcessor;
import com.merlab.signals.ml.LIFNeuronProcessor;
import com.merlab.signals.ml.LiquidStateMachineProcessor;
import com.merlab.signals.ml.STDPProcessor;
import com.merlab.signals.ml.SpikingNeuralNetworkProcessor;
import com.merlab.signals.ml.SurrogateGradientProcessor;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with neuromorphic networks (E27). */
final class DirectSpiking {

    /** Classes whose examples use every method that calculates. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.LIFNeuronProcessor",
            "com.merlab.signals.ml.SpikingNeuralNetworkProcessor",
            "com.merlab.signals.ml.IzhikevichNetworkProcessor",
            "com.merlab.signals.ml.STDPProcessor",
            "com.merlab.signals.ml.SurrogateGradientProcessor",
            "com.merlab.signals.ml.LiquidStateMachineProcessor");

    /** Two inputs over 4 steps: the first one is on 3 times, then the second one. */
    private static final double[][] FIRST = {{1, 0}, {1, 0}, {1, 0}, {0, 1}};
    private static final double[][] SECOND = {{0, 1}, {0, 1}, {0, 1}, {1, 0}};

    private DirectSpiking() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E27.1
        calls.put("com.merlab.signals.ml.LIFNeuronProcessor", () -> {
            LIFNeuronProcessor model = new LIFNeuronProcessor(0.9, 1, 0);
            LIFNeuronProcessor.Simulation simulation = new LIFNeuronProcessor.Simulation(v(0.5, 0, 0.5), v(0, 1, 0));
            return results(model.simulate(v(0.5, 0.5, 0.5, 0, 0.5)), model.initialState(),
                    model.simulateStateful(v(0.5, 0.5), new LIFNeuronProcessor.State(0.2, 0)), model.firingRate(simulation),
                    model.spikeCount(simulation));
        });
        calls.put("com.merlab.signals.ml.LIFNeuronProcessor gain", () -> results(new LIFNeuronProcessor(0.9, 1, 0, 0, 2,
                1).simulate(v(0.5, 0.5, 0.5, 0, 0.5))));
        // E27.2
        calls.put("com.merlab.signals.ml.SpikingNeuralNetworkProcessor", () -> {
            SpikingNeuralNetworkProcessor model = new SpikingNeuralNetworkProcessor(new double[][] {{1.2, 0}, {0, 1.2}},
                    0.9, 1, 0);
            return results(model.simulate(FIRST), model.zeroState(), model.simulateStateful(FIRST,
                            new SpikingNeuralNetworkProcessor.NetworkState(v(0.5, 0), v(0, 0), new int[] {0, 0})),
                    model.firingRates(new SpikingNeuralNetworkProcessor.Simulation(new double[][] {{0, 0}},
                            new double[][] {{1, 0}})),
                    model.fitReadout(List.of(FIRST, SECOND), new int[] {0, 1}, 2, 100, 0.5),
                    model.predict(FIRST, new SpikingNeuralNetworkProcessor.ReadoutModel(new double[][] {{1, -1}, {-1,
                            1}}, v(0, 0))));
        });
        calls.put("com.merlab.signals.ml.SpikingNeuralNetworkProcessor recurrent",
                () -> results(new SpikingNeuralNetworkProcessor(new double[][] {{1.2, 0}, {0, 1.2}}, new double[][] {{0,
                0.5}, {0.5, 0}}, 0.9, 1, 0, 1)
                .simulate(FIRST)));
        // E27.3
        calls.put("com.merlab.signals.ml.IzhikevichNetworkProcessor", () -> {
            IzhikevichNetworkProcessor model = izhikevich();
            return results(model.simulate(new double[][] {{10}, {10}, {10}, {10}, {10}}), model.initialState(),
                    model.simulateStateful(new double[][] {{10}, {10}}, new IzhikevichNetworkProcessor.State(v(-60),
                            v(-12))));
        });
        calls.put("com.merlab.signals.ml.IzhikevichNetworkProcessor start",
                () -> results(new IzhikevichNetworkProcessor(new double[][] {{1}}, new double[][] {{0}}, 0.02, 0.2, -65,
                8, -70, -14).initialState()));
        // E27.4
        calls.put("com.merlab.signals.ml.STDPProcessor", () -> {
            STDPProcessor model = new STDPProcessor(0.1, 0.12, 20, 20, 0, 1);
            return results(model.weightChange(0.5, v(10), v(15)), model.updateWeight(0.5, v(10), v(15)),
                    model.updateWeight(0.5, v(15), v(10)),
                    model.updateWeights(new double[][] {{0.5}}, new double[][] {{1}, {0}, {0}}, new double[][] {{0},
                            {1}, {0}}, 1));
        });
        // E27.5
        calls.put("com.merlab.signals.ml.SurrogateGradientProcessor", () -> {
            SurrogateGradientProcessor model = new SurrogateGradientProcessor(1, 5);
            return results(model.spike(1.2), model.gradient(1), model.gradients(v(0, 0.8, 1, 1.2)));
        });
        // E27.6
        calls.put("com.merlab.signals.ml.LiquidStateMachineProcessor", () -> {
            LiquidStateMachineProcessor model = new LiquidStateMachineProcessor(new double[][] {{1.2, 0}, {0, 1.2}},
                    new double[][] {{0, 0.3}, {0.3, 0}}, 0.9, 1, 0);
            return results(model.simulate(FIRST), model.initialState(),
                    model.simulateStateful(FIRST, new LiquidStateMachineProcessor.State(v(0, 0), v(0, 0))),
                    model.trainReadout(new double[][][] {FIRST, SECOND}, new double[][] {{1}, {0}}, 0.01),
                    model.predict(FIRST, new double[][] {{0.5, 0.5, 0}}));
        });
    }

    private static IzhikevichNetworkProcessor izhikevich() {
        return new IzhikevichNetworkProcessor(new double[][] {{1}}, new double[][] {{0}}, 0.02, 0.2, -65, 8);
    }

    private static double[] v(double... values) {
        return values;
    }
}
