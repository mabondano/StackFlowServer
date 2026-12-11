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
package com.merlab.stackflow.adapter.merlabcore.algorithm;

import com.merlab.signals.core.Signal;
import com.merlab.signals.data.DataSet;
import com.merlab.signals.ml.KNearestTrainer;
import com.merlab.signals.nn.trainer.BackpropLogisticTrainer;
import com.merlab.signals.nn.trainer.BackpropLogisticTrainer2;
import com.merlab.signals.nn.trainer.BackpropMLPTrainer;
import com.merlab.signals.nn.trainer.BidirectionalLSTMTrainer;
import com.merlab.signals.nn.trainer.BidirectionalRNNTrainer;
import com.merlab.signals.nn.trainer.ClockworkRNNTrainer;
import com.merlab.signals.nn.trainer.ElmanRNNTrainer;
import com.merlab.signals.nn.trainer.GRUTrainer;
import com.merlab.signals.nn.trainer.LSTMTrainer;
import com.merlab.signals.nn.trainer.LayerBackpropLogisticTrainer;
import com.merlab.signals.nn.trainer.LegacyLogisticTrainerAdapter;
import com.merlab.signals.nn.trainer.LegacyMLPTrainerAdapter;
import com.merlab.signals.nn.trainer.LinearRegressionTrainer;
import com.merlab.signals.nn.trainer.PerceptronTrainer;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** The classes that train another one: {@code RandomForestTrainer} trains a {@code RandomForestProcessor}. */
final class Trainers {

    static final String TRAIN = "train";

    /**
     * Training with them in several parts gives exactly the same as all at once, so the error can be measured in between.
     * {@code ErrorCurveTest} checks each one. Not here: the ones that use random numbers in each call.
     */
    static final Set<Class<?>> STEADY = Set.of(BackpropLogisticTrainer.class, BackpropLogisticTrainer2.class,
            BackpropMLPTrainer.class, BidirectionalLSTMTrainer.class, BidirectionalRNNTrainer.class,
            ClockworkRNNTrainer.class, ElmanRNNTrainer.class, GRUTrainer.class, LSTMTrainer.class,
            LayerBackpropLogisticTrainer.class, LegacyLogisticTrainerAdapter.class, LegacyMLPTrainerAdapter.class,
            LinearRegressionTrainer.class, PerceptronTrainer.class);

    private final List<Class<?>> classes;

    Trainers(List<Class<?>> algorithms) {
        classes = new ArrayList<>(algorithms.stream().filter(Objects::nonNull)
                .filter(type -> type.getSimpleName().contains("Trainer")).toList());
        // KNearestTrainer2 only exists for an older interface
        classes.sort(Comparator.comparing((Class<?> type) -> type != KNearestTrainer.class).thenComparing(Class::getName));
    }

    /** Who trains this class; the first one is the usual one. */
    List<Class<?>> of(Class<?> algorithm) {
        String usual = algorithm.getSimpleName().replace("Processor", "Trainer");
        return classes.stream().filter(type -> !methods(type, algorithm).isEmpty())
                .sorted(Comparator.comparing((Class<?> type) -> !type.getSimpleName().equals(usual))).toList();
    }

    List<Method> methods(Class<?> trainer, Class<?> algorithm) {
        return Arrays.stream(trainer.getMethods()).filter(method -> method.getName().equals(TRAIN) && !method.isBridge()
                && method.getParameterCount() > 1 && method.getParameterTypes()[0] == algorithm).toList();
    }

    /** Mean squared error of what the algorithm predicts for the training data. */
    static double error(Object algorithm, DataSet data, String at) {
        double sum = 0;
        int count = 0;
        try {
            Method predict = algorithm.getClass().getMethod("predict", Signal.class);
            for (int i = 0; i < data.getInputs().size(); i++) {
                Signal output = (Signal) Calls.invoke(predict, algorithm, new Object[] {data.getInputs().get(i)}, at);
                Signal target = data.getTargets().get(i);
                if (output.size() != target.size()) {
                    throw new InputProblem(at, "is not possible: the algorithm predicts " + output.size()
                            + " numbers, the targets have " + target.size());
                }
                for (int j = 0; j < target.size(); j++) {
                    double difference = output.get(j) - target.get(j);
                    sum += difference * difference;
                    count++;
                }
            }
        } catch (NoSuchMethodException e) {
            throw new InputProblem(at, "is not possible: the algorithm has no predict");
        }
        return sum / count;
    }
}
