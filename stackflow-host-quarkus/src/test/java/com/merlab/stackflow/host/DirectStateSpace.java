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
import static com.merlab.stackflow.host.DirectRecurrent.state;

import com.merlab.signals.ml.MambaSequenceProcessor;
import com.merlab.signals.ml.MambaSequenceTrainer;
import com.merlab.signals.ml.StateSpaceSequenceProcessor;
import com.merlab.signals.ml.StateSpaceSequenceTrainer;
import com.merlab.signals.ml.TransformerProcessor;
import com.merlab.signals.nn.processor.GatedStateSpaceProcessor;
import com.merlab.signals.nn.processor.HyenaProcessor;
import com.merlab.signals.nn.processor.Mamba2Processor;
import com.merlab.signals.nn.processor.MambaProcessor;
import com.merlab.signals.nn.processor.RWKVProcessor;
import com.merlab.signals.nn.processor.RetNetProcessor;
import com.merlab.signals.nn.processor.S4Processor;
import com.merlab.signals.nn.processor.S5Processor;
import com.merlab.signals.nn.processor.TransformerSSMHybridProcessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with state space models (E14). */
final class DirectStateSpace {

    /** Classes whose examples use every method. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.StateSpaceSequenceProcessor",
            "com.merlab.signals.ml.StateSpaceSequenceTrainer",
            "com.merlab.signals.nn.processor.S4Processor",
            "com.merlab.signals.nn.processor.S5Processor",
            "com.merlab.signals.ml.MambaSequenceProcessor",
            "com.merlab.signals.ml.MambaSequenceTrainer",
            "com.merlab.signals.nn.processor.MambaProcessor",
            "com.merlab.signals.nn.processor.Mamba2Processor",
            "com.merlab.signals.nn.processor.GatedStateSpaceProcessor",
            "com.merlab.signals.nn.processor.HyenaProcessor",
            "com.merlab.signals.nn.processor.RetNetProcessor",
            "com.merlab.signals.nn.processor.RWKVProcessor",
            "com.merlab.signals.nn.processor.TransformerSSMHybridProcessor");

    private static final double[][] BITS = {{1, 0, 1, 1, 0}, {0, 0, 1, 0, 1}};
    private static final double[][] BITS_BEFORE = {{0, 1, 0, 1, 1}, {0, 0, 0, 1, 0}};

    private DirectStateSpace() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E14.1
        calls.put("com.merlab.signals.ml.StateSpaceSequenceProcessor", () -> {
            StateSpaceSequenceTrainer.TrainingResult learned = new StateSpaceSequenceTrainer(500, 0.5)
                    .train(new StateSpaceSequenceProcessor(0, 1), impulses(), memories());
            return results(Map.of("loss", learned.loss(), "epochs", learned.epochs()),
                    learned.model().stateTrajectory(new double[] {1, 1, 1, 1}),
                    learned.model().finalState(new double[] {1, 1, 1, 1}));
        });
        calls.put("com.merlab.signals.ml.StateSpaceSequenceTrainer", () -> {
            StateSpaceSequenceTrainer.TrainingResult learned = new StateSpaceSequenceTrainer(20, 0.5)
                    .train(new StateSpaceSequenceProcessor(0, 1), impulses(), memories());
            return results(Map.of("model", state(learned.model()), "loss", learned.loss(), "epochs", learned.epochs()),
                    StateSpaceSequenceTrainer.meanSquaredError(new StateSpaceSequenceProcessor(0.8, 0.2),
                            impulses(), memories()));
        });
        // E14.2
        calls.put("com.merlab.signals.nn.processor.S4Processor", () -> {
            S4Processor model = new S4Processor(2, 0.5, 0.9, 42);
            List<Object> results = new ArrayList<>(results(model.predict(signal(0, 0, 2, 4, 3, -1)), null));
            model.updateParameters(new double[] {0.5, 0.9, 0.5, 0.1, 1, -1, 0});
            results.add(model.predict(signal(0, 0, 2, 4, 3, -1)));
            model.resetState();
            results.add(null);
            results.add(model.step(2));
            results.add(model.step(0));
            return results;
        });
        // E14.3
        calls.put("com.merlab.signals.nn.processor.S5Processor", () -> {
            S5Processor model = new S5Processor(1, 2, 1, 0.9, 42);
            List<Object> results = new ArrayList<>(results(model.predict(signal(0, 1, 1, 0, 0)), null));
            model.updateParameters(new double[] {0, 0, 1, 0, 1, 0, 0, 1});
            results.add(model.predict(signal(0, 1, 1, 0, 0)));
            model.resetState();
            results.add(null);
            results.add(model.step(new double[] {1}));
            results.add(model.step(new double[] {0}));
            return results;
        });
        // E14.4
        calls.put("com.merlab.signals.ml.MambaSequenceProcessor", () -> {
            MambaSequenceTrainer.TrainingResult learned = new MambaSequenceTrainer(300, 0.05, 0.00001).train(
                    MambaSequenceProcessor.random(1, 2, 1, 2, 42), columns(BITS), columns(BITS_BEFORE));
            return results(Map.of("loss", learned.loss(), "epochs", learned.epochs()),
                    learned.model().forward(column(0, 1, 1, 0, 0)), MambaSequenceProcessor.parameterCount(1, 1, 1, 1),
                    null);
        });
        calls.put("com.merlab.signals.ml.MambaSequenceTrainer", () -> {
            MambaSequenceProcessor initial = new MambaSequenceProcessor(1, 1, 1, 1, new double[] {0.3, 0.1, -0.2,
                    0.1, 0.2, 0.4, 0.1, 0.3,
                    0.2, 0.5, 0.1, -0.1, 0.2, 0.6, 0.0});
            MambaSequenceTrainer.TrainingResult learned = new MambaSequenceTrainer(20, 0.05, 0.00001)
                    .train(initial, columns(BITS), columns(BITS_BEFORE));
            return results(Map.of("model", state(learned.model()), "loss", learned.loss(), "epochs", learned.epochs()),
                    MambaSequenceTrainer.meanSquaredError(initial, columns(BITS), columns(BITS_BEFORE)));
        });
        // E14.5
        calls.put("com.merlab.signals.nn.processor.MambaProcessor", () -> {
            MambaProcessor model = new MambaProcessor(1, 0.5, 0.9, 42);
            List<Object> results = new ArrayList<>(results(model.predict(signal(1, -1, -1, 2)), null));
            model.updateParameters(new double[] {0.5, 1, 1, 8, 8, 0});
            results.add(model.predict(signal(1, -1, -1, 2)));
            model.resetState();
            results.add(null);
            results.add(model.step(1));
            results.add(model.step(0));
            return results;
        });
        calls.put("com.merlab.signals.nn.processor.Mamba2Processor", () -> {
            Mamba2Processor model = new Mamba2Processor(2, 1, 0.5, 0.9, 42);
            List<Object> results = new ArrayList<>(results(model.predict(signal(1, -1, -1, 2)), null));
            model.updateParameters(new double[] {0.5, 0.5, 1, 1, 1, 1, 0, 8, 0, 8, 0});
            results.add(model.predict(signal(1, -1, -1, 2)));
            model.resetState();
            results.add(null);
            results.add(model.step(1));
            results.add(model.step(0));
            return results;
        });
        // E14.6
        calls.put("com.merlab.signals.nn.processor.GatedStateSpaceProcessor", () -> {
            GatedStateSpaceProcessor model = new GatedStateSpaceProcessor(1, 42);
            List<Object> results = new ArrayList<>(results(model.predict(signal(-1, 1, -1, -1)), null));
            model.updateParameters(new double[] {2, 8, 1, 0});
            results.add(model.predict(signal(-1, 1, -1, -1)));
            model.resetState();
            results.add(null);
            results.add(model.step(1));
            results.add(model.step(0));
            return results;
        });
        // E14.7
        calls.put("com.merlab.signals.nn.processor.HyenaProcessor", () -> {
            HyenaProcessor model = new HyenaProcessor(3, 42);
            List<Object> results = new ArrayList<>(results(model.predict(signal(0, 1, 1, 0, 0)), null));
            model.updateParameters(new double[] {0, 2, 0, 0, 0});
            results.add(model.predict(signal(0, 1, 1, 0, 0)));
            model.resetState();
            results.add(null);
            results.add(model.step(1));
            results.add(model.step(0));
            return results;
        });
        // E14.8
        calls.put("com.merlab.signals.nn.processor.RetNetProcessor", () -> {
            RetNetProcessor model = new RetNetProcessor(2, 0.5, 0.9, 42);
            List<Object> results = new ArrayList<>(results(model.predict(signal(1, 0, 0, 0)), null));
            model.updateParameters(new double[] {0.5, 0.9, 1, 1, 1, 1, 0});
            results.add(model.predict(signal(1, 0, 0, 0)));
            model.resetState();
            results.add(null);
            results.add(model.step(1));
            results.add(model.step(0));
            return results;
        });
        calls.put("com.merlab.signals.nn.processor.RWKVProcessor", () -> {
            RWKVProcessor model = new RWKVProcessor(1, 0.5, 0.9, 42);
            List<Object> results = new ArrayList<>(results(model.predict(signal(1, 1, 1, 0, 0)), null));
            model.updateParameters(new double[] {0.8, 0, 1, 0, 0, 0});
            results.add(model.predict(signal(1, 1, 1, 0, 0)));
            model.resetState();
            results.add(null);
            results.add(model.step(1));
            results.add(model.step(0));
            return results;
        });
        // E14.9
        calls.put("com.merlab.signals.nn.processor.TransformerSSMHybridProcessor", () -> results(
                new TransformerSSMHybridProcessor(new GatedStateSpaceProcessor(4, 151), new TransformerProcessor(1,
                        0.5, 0), 0.6)
                        .predict(signal(1, 0.5, 0, -0.5)), null));
    }

    private static List<double[]> impulses() {
        return List.of(new double[] {1, 0, 0, 0}, new double[] {1, 1, -1, 0});
    }

    /** What is left of them when 0.8 of the memory stays at each step. */
    private static List<double[]> memories() {
        return List.of(new double[] {0.2, 0.16, 0.128, 0.1024}, new double[] {0.2, 0.36, 0.088, 0.0704});
    }

    /** One number at each moment. */
    private static double[][] column(double... values) {
        return Arrays.stream(values).mapToObj(value -> new double[] {value}).toArray(double[][]::new);
    }

    private static List<double[][]> columns(double[][] sequences) {
        return Arrays.stream(sequences).map(DirectStateSpace::column).toList();
    }
}
