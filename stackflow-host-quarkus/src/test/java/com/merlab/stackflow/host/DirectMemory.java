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
import static com.merlab.stackflow.host.DirectRecurrent.memory;
import static com.merlab.stackflow.host.DirectRecurrent.state;
import static com.merlab.stackflow.host.DirectRecurrent.trained;

import com.merlab.signals.core.Signal;
import com.merlab.signals.ml.BoltzmannMachineProcessor;
import com.merlab.signals.ml.DeepBeliefNetworkProcessor;
import com.merlab.signals.ml.DeepBoltzmannMachineProcessor;
import com.merlab.signals.ml.EndToEndMemoryNetworkProcessor;
import com.merlab.signals.ml.HopfieldProcessor;
import com.merlab.signals.ml.MemoryNetworkProcessor;
import com.merlab.signals.ml.RestrictedBoltzmannMachineProcessor;
import com.merlab.signals.nn.processor.DifferentiableComputerProcessor;
import com.merlab.signals.nn.processor.NeuralTuringMachineProcessor;
import com.merlab.signals.nn.trainer.DifferentiableComputerTrainer;
import com.merlab.signals.nn.trainer.NeuralTuringMachineTrainer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with networks with a memory and energy networks (E15). */
final class DirectMemory {

    /** Classes whose examples use every method. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.HopfieldProcessor",
            "com.merlab.signals.ml.BoltzmannMachineProcessor",
            "com.merlab.signals.ml.RestrictedBoltzmannMachineProcessor",
            "com.merlab.signals.ml.DeepBeliefNetworkProcessor",
            "com.merlab.signals.ml.DeepBoltzmannMachineProcessor",
            "com.merlab.signals.ml.MemoryNetworkProcessor",
            "com.merlab.signals.ml.EndToEndMemoryNetworkProcessor",
            "com.merlab.signals.nn.processor.NeuralTuringMachineProcessor",
            "com.merlab.signals.nn.trainer.NeuralTuringMachineTrainer",
            "com.merlab.signals.nn.processor.DifferentiableComputerProcessor",
            "com.merlab.signals.nn.trainer.DifferentiableComputerTrainer");

    private DirectMemory() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E15.1
        calls.put("com.merlab.signals.ml.HopfieldProcessor", () -> {
            HopfieldProcessor model = new HopfieldProcessor().fit(List.of(
                    signal(1, 1, 1, 1, -1, -1, -1, -1), signal(1, -1, 1, -1, 1, -1, 1, -1)));
            Signal damaged = signal(1, 1, 1, -1, -1, -1, -1, -1);
            return results(null, model.recall(damaged, 10), model.energy(damaged),
                    model.energy(signal(1, 1, 1, 1, -1, -1, -1, -1)));
        });
        // E15.2
        calls.put("com.merlab.signals.ml.BoltzmannMachineProcessor", () -> {
            BoltzmannMachineProcessor model = new BoltzmannMachineProcessor(new double[3][3], new double[3], 1, 42)
                    .trainContrastiveDivergence(new int[][] {{1, 1, 0}, {0, 0, 1}}, 300, 0.1, 1, 7);
            return results(null, model.probabilityOfOne(1, new int[] {1, 0, 0}),
                    model.probabilityOfOne(1, new int[] {0, 0, 1}), model.energy(new int[] {1, 1, 0}),
                    model.energy(new int[] {1, 0, 1}), model.sample(new int[] {1, 0, 0}, 5));
        });
        calls.put("com.merlab.signals.ml.RestrictedBoltzmannMachineProcessor", () -> {
            RestrictedBoltzmannMachineProcessor model = new RestrictedBoltzmannMachineProcessor(
                    new double[][] {{0.1, 0.1, -0.1, -0.1}, {-0.1, -0.1, 0.1, 0.1}}, new double[4], new double[2], 1, 42)
                    .trainContrastiveDivergence(patterns(), 300, 0.2, 1, 7);
            return results(null, model.hiddenProbabilities(new int[] {1, 1, 0, 0}),
                    model.visibleProbabilities(new int[] {1, 0}),
                    model.reconstructionProbabilities(new int[] {1, 0, 0, 0}, 1),
                    model.sampleVisible(new int[] {1, 0, 0, 0}, 3));
        });
        // E15.3
        calls.put("com.merlab.signals.ml.DeepBeliefNetworkProcessor", () -> {
            DeepBeliefNetworkProcessor model = DeepBeliefNetworkProcessor.trainGreedy(
                    patterns(), new int[] {3, 2}, 300, 0.2, 1, 1, 42);
            return results(model.infer(new double[] {1, 1, 0, 0}), model.infer(new double[] {0, 0, 1, 1}),
                    model.infer(new double[] {1, 0, 0, 0}));
        });
        calls.put("com.merlab.signals.ml.DeepBoltzmannMachineProcessor", () -> {
            DeepBoltzmannMachineProcessor model = new DeepBoltzmannMachineProcessor(
                    new double[][][] {{{0.1, 0.1, -0.1, -0.1}, {-0.1, -0.1, 0.1, 0.1}}, {{0.1, -0.1}}},
                    new double[][] {new double[4], new double[2], new double[1]}, 1, 42)
                    .trainContrastiveDivergence(patterns(), 300, 0.2, 1, 7);
            return results(null, model.reconstructionProbabilities(new int[] {1, 0, 0, 0}, 3),
                    model.energy(new int[][] {{1, 1, 0, 0}, {0, 1}, {0}}),
                    model.energy(new int[][] {{1, 0, 1, 0}, {0, 1}, {0}}),
                    model.probabilityOfOne(0, 1, new int[][] {{1, 0, 0, 0}, {0, 1}, {0}}),
                    model.sample(new int[][] {{1, 1, 0, 0}, {0, 0}, {0}}, 3), model.layerSize(1));
        });
        // E15.4
        calls.put("com.merlab.signals.ml.MemoryNetworkProcessor", () -> {
            MemoryNetworkProcessor model = new MemoryNetworkProcessor(keys(),
                    new double[][] {{101, 102, 103}, {201, 202, 203}, {301, 302, 303}}, 1, 0.1);
            return results(model.attentionWeights(new double[] {0, 1, 0}), model.read(new double[] {0, 1, 0}));
        });
        calls.put("com.merlab.signals.ml.EndToEndMemoryNetworkProcessor", () -> {
            EndToEndMemoryNetworkProcessor model = new EndToEndMemoryNetworkProcessor(keys(),
                    new double[][] {{0, 1, 0}, {0, 0, 1}, {1, 0, 0}},
                    new double[][] {{3, 0, 0}, {0, 3, 0}, {0, 0, 3}}, 2, 0.1);
            return results(model.attentionWeights(new double[] {1, 0, 0}), model.answer(new double[] {1, 0, 0}));
        });
        // E15.5
        calls.put("com.merlab.signals.nn.processor.NeuralTuringMachineProcessor", () -> results(null,
                new NeuralTuringMachineTrainer().train(new NeuralTuringMachineProcessor(4, 1, 3, 1, 1, 42), memory(),
                        500, 0.02).predict(signal(0, 1, 1, 0, 0))));
        calls.put("com.merlab.signals.nn.processor.NeuralTuringMachineProcessor by hand", () -> {
            NeuralTuringMachineProcessor model = new NeuralTuringMachineProcessor(3, 1, 1, 1, 1, 1, 1, 42);
            List<Object> results = new ArrayList<>();
            model.write(0, 1, 0, 3);
            results.add(null);
            results.add(model.read(1, 1));
            results.add(model.addressWeights(1, 1));
            model.resetMemory();
            results.add(null);
            results.add(model.read(1, 1));
            results.add(model.predictStateful(signal(1, 0)));
            results.add(model.step(0));
            model.resetState();
            results.add(null);
            results.add(model.step(0));
            double[] same = new double[39];
            Arrays.fill(same, 0.1);
            model.updateParameters(same);
            results.add(null);
            results.add(model.predict(signal(1, 0)));
            return results;
        });
        calls.put("com.merlab.signals.nn.trainer.NeuralTuringMachineTrainer", () -> {
            NeuralTuringMachineTrainer trainer = new NeuralTuringMachineTrainer(0.02, 71);
            return results(state(trainer.train(new NeuralTuringMachineProcessor(4, 1, 3, 1, 1, 42), memory(), 20, 0.02)),
                    trained(trainer.trainWithErrors(new NeuralTuringMachineProcessor(4, 1, 3, 1, 1, 42), memory(), 20,
                            0.02)),
                    NeuralTuringMachineTrainer.meanSquaredError(new NeuralTuringMachineProcessor(4, 1, 3, 1, 1, 42),
                            memory()));
        });
        // E15.6
        calls.put("com.merlab.signals.nn.processor.DifferentiableComputerProcessor", () -> results(null,
                new DifferentiableComputerTrainer().train(new DifferentiableComputerProcessor(4, 1, 3, 1, 42), memory(),
                        500, 0.02).predict(signal(0, 1, 1, 0, 0))));
        calls.put("com.merlab.signals.nn.processor.DifferentiableComputerProcessor by hand", () -> {
            DifferentiableComputerProcessor model = new DifferentiableComputerProcessor(3, 1, 1, 1, 1, 1, 42);
            List<Object> results = new ArrayList<>();
            model.write(10, 5, 1);
            results.add(null);
            model.write(-10, 3, 1);
            results.add(null);
            results.add(model.attentionWeights(10));
            results.add(model.read(10));
            results.add(model.read(-10));
            model.resetMemory();
            results.add(null);
            results.add(model.predictWithKeys(signal(10, -10), signal(5, 3)));
            results.add(model.predictStateful(signal(1, 0)));
            results.add(model.step(0));
            model.resetState();
            results.add(null);
            results.add(model.step(0));
            double[] same = new double[31];
            Arrays.fill(same, 0.1);
            model.updateParameters(same);
            results.add(null);
            results.add(model.predict(signal(1, 0)));
            return results;
        });
        calls.put("com.merlab.signals.nn.trainer.DifferentiableComputerTrainer", () -> {
            DifferentiableComputerTrainer trainer = new DifferentiableComputerTrainer(0.02, 83);
            return results(state(trainer.train(new DifferentiableComputerProcessor(4, 1, 3, 1, 42), memory(), 20, 0.02)),
                    trained(trainer.trainWithErrors(new DifferentiableComputerProcessor(4, 1, 3, 1, 42), memory(), 20,
                            0.02)),
                    DifferentiableComputerTrainer.meanSquaredError(new DifferentiableComputerProcessor(4, 1, 3, 1, 42),
                            memory()));
        });
    }

    private static int[][] patterns() {
        return new int[][] {{1, 1, 0, 0}, {0, 0, 1, 1}};
    }

    private static double[][] keys() {
        return new double[][] {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
    }
}
