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

import com.merlab.signals.data.DataSet;
import com.merlab.signals.ml.ExtremeLearningMachineProcessor;
import com.merlab.signals.ml.RBFNetworkProcessor;
import com.merlab.signals.ml.ReservoirComputingProcessor;
import com.merlab.signals.nn.processor.BidirectionalLSTMProcessor;
import com.merlab.signals.nn.processor.BidirectionalRNNProcessor;
import com.merlab.signals.nn.processor.ClockworkRNNProcessor;
import com.merlab.signals.nn.processor.ElmanRNNProcessor;
import com.merlab.signals.nn.processor.GRUProcessor;
import com.merlab.signals.nn.processor.LSTMProcessor;
import com.merlab.signals.nn.trainer.BidirectionalLSTMTrainer;
import com.merlab.signals.nn.trainer.BidirectionalRNNTrainer;
import com.merlab.signals.nn.trainer.ClockworkRNNTrainer;
import com.merlab.signals.nn.trainer.ElmanRNNTrainer;
import com.merlab.signals.nn.trainer.GRUTrainer;
import com.merlab.signals.nn.trainer.LSTMTrainer;
import com.merlab.signals.nn.trainer.TrainingResult;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} with networks that remember what came before (E13). */
final class DirectRecurrent {

    /** Classes whose examples use every method. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.nn.processor.ElmanRNNProcessor",
            "com.merlab.signals.nn.trainer.ElmanRNNTrainer",
            "com.merlab.signals.nn.processor.LSTMProcessor",
            "com.merlab.signals.nn.trainer.LSTMTrainer",
            "com.merlab.signals.nn.processor.GRUProcessor",
            "com.merlab.signals.nn.trainer.GRUTrainer",
            "com.merlab.signals.nn.processor.BidirectionalRNNProcessor",
            "com.merlab.signals.nn.trainer.BidirectionalRNNTrainer",
            "com.merlab.signals.nn.processor.BidirectionalLSTMProcessor",
            "com.merlab.signals.nn.trainer.BidirectionalLSTMTrainer",
            "com.merlab.signals.nn.processor.ClockworkRNNProcessor",
            "com.merlab.signals.nn.trainer.ClockworkRNNTrainer",
            "com.merlab.signals.ml.ReservoirComputingProcessor",
            "com.merlab.signals.ml.ExtremeLearningMachineProcessor",
            "com.merlab.signals.ml.RBFNetworkProcessor");

    private DirectRecurrent() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E13.1
        calls.put("com.merlab.signals.nn.processor.ElmanRNNProcessor", () -> {
            ElmanRNNProcessor model = new ElmanRNNTrainer().train(new ElmanRNNProcessor(2, 42), memory(), 600, 0.2);
            List<Object> results = new ArrayList<>(results(null, model.predict(signal(0, 1, 1, 0, 0))));
            results.add(model.predictStateful(signal(1, 0)));
            results.add(model.predictStateful(signal(1)));
            results.add(model.step(0));
            model.resetState();
            results.add(null);
            results.add(model.step(0));
            model.setOutputBias(0.5);
            results.add(null);
            results.add(model.step(0));
            model.updateParameters(new double[] {0.5, -0.3}, new double[][] {{0.1, 0.2}, {-0.2, 0.3}}, new double[] {0, 0.1},
                    new double[] {0.2, 0.4}, 0.5);
            results.add(null);
            results.add(model.predict(signal(1, 0, 1)));
            return results;
        });
        calls.put("com.merlab.signals.nn.trainer.ElmanRNNTrainer", () ->
                results(state(new ElmanRNNTrainer().train(new ElmanRNNProcessor(2, 42), memory(), 20, 0.2)),
                trained(new ElmanRNNTrainer().trainWithErrors(new ElmanRNNProcessor(2, 42), memory(), 20, 0.2))));
        // E13.2
        calls.put("com.merlab.signals.nn.processor.LSTMProcessor memory", () -> {
            LSTMProcessor model = new LSTMTrainer().train(new LSTMProcessor(2, 42), memory(), 1500, 0.5);
            List<Object> results = new ArrayList<>(results(null, model.predict(signal(0, 1, 1, 0, 0))));
            results.add(model.predictStateful(signal(1, 0)));
            results.add(model.predictStateful(signal(1)));
            results.add(model.step(0));
            model.resetState();
            results.add(null);
            results.add(model.step(0));
            model.setOutputBias(0.5);
            results.add(null);
            results.add(model.step(0));
            model.updateParameters(new double[] {0.5, -0.3}, new double[] {0.2, 0.4}, new double[] {0.3, 0.1},
                    new double[] {1, -1},
                    new double[][] {{0.1, 0.2}, {-0.2, 0.3}}, new double[][] {{0.3, 0}, {0, 0.3}},
                    new double[][] {{0, 0.1}, {0.1, 0}}, new double[][] {{0.5, 0}, {0, -0.5}}, new double[] {0, 0},
                    new double[] {1, 1}, new double[] {0, 0.2}, new double[] {0, 0}, new double[] {1, 0.5}, 0.1);
            results.add(null);
            results.add(model.predict(signal(1, 0, 1)));
            return results;
        });
        calls.put("com.merlab.signals.nn.trainer.LSTMTrainer", () ->
                results(state(new LSTMTrainer().train(new LSTMProcessor(2, 42), memory(), 20, 0.2)),
                trained(new LSTMTrainer().trainWithErrors(new LSTMProcessor(2, 42), memory(), 20, 0.2))));
        // E13.3
        calls.put("com.merlab.signals.nn.processor.GRUProcessor", () -> {
            GRUProcessor model = new GRUTrainer().train(new GRUProcessor(2, 42), memory(), 1500, 0.5);
            List<Object> results = new ArrayList<>(results(null, model.predict(signal(0, 1, 1, 0, 0))));
            results.add(model.predictStateful(signal(1, 0)));
            results.add(model.predictStateful(signal(1)));
            results.add(model.step(0));
            model.resetState();
            results.add(null);
            results.add(model.step(0));
            model.setOutputBias(0.5);
            results.add(null);
            results.add(model.step(0));
            model.updateParameters(new double[] {0.5, -0.3}, new double[] {0.2, 0.4}, new double[] {1, -1},
                    new double[][] {{0.1, 0.2}, {-0.2, 0.3}}, new double[][] {{0.3, 0}, {0, 0.3}},
                    new double[][] {{0.5, 0}, {0, -0.5}}, new double[] {0, 0}, new double[] {1, 1},
                    new double[] {0, 0.2}, new double[] {1, 0.5}, 0.1);
            results.add(null);
            results.add(model.predict(signal(1, 0, 1)));
            return results;
        });
        calls.put("com.merlab.signals.nn.trainer.GRUTrainer", () ->
                results(state(new GRUTrainer().train(new GRUProcessor(2, 42), memory(), 20, 0.2)),
                trained(new GRUTrainer().trainWithErrors(new GRUProcessor(2, 42), memory(), 20, 0.2))));
        // E13.4
        calls.put("com.merlab.signals.nn.processor.BidirectionalRNNProcessor", () -> {
            BidirectionalRNNProcessor model = new BidirectionalRNNTrainer().train(
                    new BidirectionalRNNProcessor(2, 1, 2), around(), 600, 0.2);
            return results(null, model.predict(signal(0, 1, 1, 0, 0)), model.predictChannels(signal(0, 1, 1, 0, 0)));
        });
        calls.put("com.merlab.signals.nn.trainer.BidirectionalRNNTrainer", () ->
                results(state(new BidirectionalRNNTrainer().train(
                        new BidirectionalRNNProcessor(2, 1, 2), memory(), 20, 0.2)),
                trained(new BidirectionalRNNTrainer().trainWithErrors(
                        new BidirectionalRNNProcessor(2, 1, 2), memory(), 20, 0.2))));
        // E13.5
        calls.put("com.merlab.signals.nn.processor.BidirectionalLSTMProcessor", () -> {
            BidirectionalLSTMProcessor model = new BidirectionalLSTMTrainer().train(
                    new BidirectionalLSTMProcessor(2, 1, 2), around(), 1500, 0.5);
            return results(null, model.predict(signal(0, 1, 1, 0, 0)), model.predictChannels(signal(0, 1, 1, 0, 0)));
        });
        calls.put("com.merlab.signals.nn.trainer.BidirectionalLSTMTrainer", () ->
                results(state(new BidirectionalLSTMTrainer().train(
                        new BidirectionalLSTMProcessor(2, 1, 2), memory(), 20, 0.2)),
                trained(new BidirectionalLSTMTrainer().trainWithErrors(
                        new BidirectionalLSTMProcessor(2, 1, 2), memory(), 20, 0.2))));
        // E13.6
        calls.put("com.merlab.signals.nn.processor.ClockworkRNNProcessor", () -> {
            ClockworkRNNProcessor model = new ClockworkRNNTrainer().train(
                    new ClockworkRNNProcessor(new int[] {1, 2}, new int[] {2, 1}, 42), memory(), 600, 0.2);
            List<Object> results = new ArrayList<>(results(null, model.predict(signal(0, 1, 1, 0, 0)),
                    model.moduleWidth(0), model.moduleOffset(1), model.moduleOfUnit(2), model.isConnectionAllowed(2, 0)));
            results.add(model.predictStateful(signal(1, 0)));
            results.add(model.predictStateful(signal(1)));
            results.add(model.step(0));
            model.resetState();
            results.add(null);
            results.add(model.step(0));
            model.updateParameters(new double[] {0.5, -0.3, 0.2},
                    new double[][] {{0.1, 0.2, 0.3}, {-0.2, 0.3, 0.1}, {0, 0, 0.4}},
                    new double[] {0, 0.1, 0}, new double[] {0.2, 0.4, 1}, 0.5);
            results.add(null);
            results.add(model.predict(signal(1, 0, 1)));
            return results;
        });
        calls.put("com.merlab.signals.nn.trainer.ClockworkRNNTrainer", () ->
                results(state(new ClockworkRNNTrainer().train(
                        new ClockworkRNNProcessor(new int[] {1, 2}, new int[] {2, 1}, 42), memory(), 20, 0.2)),
                trained(new ClockworkRNNTrainer().trainWithErrors(
                        new ClockworkRNNProcessor(new int[] {1, 2}, new int[] {2, 1}, 42), memory(), 20, 0.2))));
        // E13.7
        calls.put("com.merlab.signals.ml.ReservoirComputingProcessor", () -> {
            ReservoirComputingProcessor memory = new ReservoirComputingProcessor(3, 42);
            ReservoirComputingProcessor.ReadoutModel learned = memory.fitReadout(List.of(new double[] {-1, -0.5},
                    new double[] {0, 0}, new double[] {1, 0.5}), new double[] {-1, 0, 1}, 0.000001);
            return results(Map.of("weights", learned.weights(), "bias", learned.bias()),
                    memory.predict(new double[] {0.8, 0.4}, learned), memory.finalState(new double[] {0, 0.5, 1}),
                    memory.stateTrajectory(new double[] {0, 0.5, 1}),
                    memory.stateTrajectory(new double[] {0, 0.5}, new double[] {0.1, 0.2, 0.3}));
        });
        // E13.8
        calls.put("com.merlab.signals.ml.ExtremeLearningMachineProcessor", () -> {
            ExtremeLearningMachineProcessor model = ExtremeLearningMachineProcessor.train(xor(),
                    new double[][] {{0}, {1}, {1}, {0}}, 6, ExtremeLearningMachineProcessor.Activation.TANH, 2, 0.0001, 42);
            return results(model.predictAll(xor()), model.predict(new double[] {1, 0}));
        });
        calls.put("com.merlab.signals.ml.RBFNetworkProcessor", () -> {
            RBFNetworkProcessor model = RBFNetworkProcessor.train(xor(), 2, xor(), new double[] {0, 1, 1, 0}, 0.0001);
            return results(model.predictAll(xor()), model.predict(new double[] {0.9, 0.1}));
        });
    }

    /** The target is the value before. */
    private static DataSet memory() {
        return new DataSet(List.of(signal(1, 0, 1, 1, 0), signal(0, 0, 1, 0, 1)),
                List.of(signal(0, 1, 0, 1, 1), signal(0, 0, 0, 1, 0)));
    }

    /** The target is the value after. */
    private static DataSet around() {
        return new DataSet(List.of(signal(1, 0, 1, 1, 0), signal(0, 0, 1, 0, 1)),
                List.of(signal(0, 1, 1, 0, 1), signal(0, 1, 0, 1, 0)));
    }

    private static double[][] xor() {
        return new double[][] {{0, 0}, {0, 1}, {1, 0}, {1, 1}};
    }

    private static Object trained(TrainingResult<?> result) {
        return Map.of("epochErrors", result.epochErrors(), "model", state(result.model()));
    }

    /** Everything that a network tells about itself. */
    private static Map<String, Object> state(Object model) {
        Map<String, Object> state = new HashMap<>();
        for (Method method : model.getClass().getDeclaredMethods()) {
            if (Modifier.isPublic(method.getModifiers()) && method.getParameterCount() == 0
                    && method.getReturnType() != void.class) {
                String name = method.getName().startsWith("get")
                        ? method.getName().substring(3, 4).toLowerCase() + method.getName().substring(4) : method.getName();
                try {
                    Object value = method.invoke(model);
                    state.put(name, value.getClass().getName().startsWith("com.merlab.") ? state(value) : value);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return state;
    }
}
