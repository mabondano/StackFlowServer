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

import static com.merlab.stackflow.adapter.merlabcore.algorithm.AlgorithmEngineTest.action;
import static com.merlab.stackflow.adapter.merlabcore.algorithm.AlgorithmEngineTest.json;
import static com.merlab.stackflow.adapter.merlabcore.algorithm.AlgorithmEngineTest.run;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.adapter.merlabcore.MerLabCoreAdapter;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun.Action;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** {@code errorEvery} (E4.11, DA-012): the error curve, without changing what is learned. */
class ErrorCurveTest {

    private static final String PACKAGE = "com.merlab.signals.nn.processor.";
    private static final String CLASSES = "{'inputs':[[0.1,0.2],[0.8,0.9],[0.2,0.1]],'targets':[[0],[1],[0]]}";
    private static final String SEQUENCES =
            "{'inputs':[[0.1,0.2,0.3],[0.2,0.3,0.4]],'targets':[[0.2,0.3,0.4],[0.3,0.4,0.5]]}";
    private static final String LAYER = "{'weights':[[0.5,-0.4]],'biases':[0.1],'activation':'SIGMOID'}";

    private static Action train(String trainer, String data, String dataName, Integer errorEvery) {
        return new Action("train", json("{'" + dataName + "':" + data + ",'epochs':60,'learningRate':0.05}"), trainer, null,
                errorEvery);
    }

    /** In parts of 10 or 25 epochs, or all 60 at once: the numbers at the end are the same to the last digit. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "BackpropLogisticTrainer      | LogisticRegressionProcessor      | {'weights':[0.1,0.2],'bias':0}          | data",
        "BackpropLogisticTrainer2     | LogisticRegressionProcessor      | {'weights':[0.1,0.2],'bias':0}          | data",
        "LegacyLogisticTrainerAdapter | LogisticRegressionProcessor      | {'weights':[0.1,0.2],'bias':0}          | data",
        "LayerBackpropLogisticTrainer | LayerLogisticRegressionProcessor | {'layer':LAYER}                         | data",
        "BackpropMLPTrainer           | MultiLayerPerceptronProcessor    | {'layers':[LAYER]}                      | data",
        "LegacyMLPTrainerAdapter      | MultiLayerPerceptronProcessor    | {'layers':[LAYER]}                      | data",
        "LinearRegressionTrainer      | RegressionModel                  | {'weights':[0.1,0.2],'bias':0}          | dataSet",
        "PerceptronTrainer | ConfigPerceptronProcessor | {'weights':[0.1,0.2],'bias':0,'activation':'BINARY_STEP'}  | data",
        "LSTMTrainer                  | LSTMProcessor                    | {'hiddenSize':3,'seed':1}               | data",
        "GRUTrainer                   | GRUProcessor                     | {'hiddenSize':3,'seed':1}               | data",
        "ElmanRNNTrainer              | ElmanRNNProcessor                | {'hiddenSize':3,'seed':1}               | data",
        "BidirectionalLSTMTrainer | BidirectionalLSTMProcessor | {'hiddenSize':3,'forwardSeed':1,'backwardSeed':2} | data",
        "BidirectionalRNNTrainer  | BidirectionalRNNProcessor  | {'hiddenSize':3,'forwardSeed':1,'backwardSeed':2} | data",
        "ClockworkRNNTrainer | ClockworkRNNProcessor | {'periods':[1,2],'moduleWidths':[2,2],'seed':1}            | data"})
    void learnsTheSame(String trainer, String algorithm, String params, String dataName) {
        boolean sequence = algorithm.contains("RNN") || algorithm.contains("LSTM") || algorithm.contains("GRU");
        String data = sequence ? SEQUENCES : CLASSES;
        String id = id(algorithm);
        String values = params.replace("LAYER", LAYER);
        Action predict = action("predict", "{'" + inputOf(id) + "':" + (sequence ? "[0.1,0.2,0.3]}" : "[0.1,0.2]}"));

        AlgorithmOutcome whole = run(id, null, values, train(trainer, data, dataName, null), predict);
        AlgorithmOutcome parts = run(id, null, values, train(trainer, data, dataName, 10), predict);
        AlgorithmOutcome uneven = run(id, null, values, train(trainer, data, dataName, 25), predict);
        assertEquals(whole.results().get(1), parts.results().get(1));
        assertEquals(whole.results().get(1), uneven.results().get(1));
        assertEquals(whole.state(), parts.state());
        assertEquals(6, parts.results().get(0).errors().size());
        assertEquals(3, uneven.results().get(0).errors().size()); // 25, 25 and 10 epochs
        assertEquals(parts.results().get(0).errors().get(5), uneven.results().get(0).errors().get(2));
        assertTrue(Trainers.STEADY.stream().map(Class::getSimpleName).collect(Collectors.toSet()).contains(trainer));
    }

    private static String id(String algorithm) {
        return algorithm.equals("RegressionModel") ? "com.merlab.signals.nn.model.RegressionModel" : PACKAGE + algorithm;
    }

    private static String inputOf(String id) {
        return new MerLabCoreAdapter().describeAlgorithm(id).actions().stream()
                .filter(call -> call.name().equals("predict")).findFirst().orElseThrow().inputs().get(0).name();
    }

    @Test
    void theErrorIsTheMeanSquare() {
        AlgorithmOutcome outcome = run(PACKAGE + "MultiLayerPerceptronProcessor", null, "{'layers':[" + LAYER + "]}",
                train(null, CLASSES, "data", 60), action("predict", "{'features':[0.1,0.2]}"),
                action("predict", "{'features':[0.8,0.9]}"), action("predict", "{'features':[0.2,0.1]}"));
        double sum = 0;
        for (int i = 0; i < 3; i++) {
            double predicted = (double) ((List<?>) outcome.results().get(i + 1).value()).get(0);
            sum += Math.pow(predicted - (i == 1 ? 1 : 0), 2);
        }
        assertEquals(sum / 3, outcome.results().get(0).errors().get(0), 1e-15);
    }

    /** Since 0.4.0 two trainers of MerLabCore tell the error of every epoch themselves: the same numbers. */
    @Test
    void theSameAsMerLabCore() {
        String network = "{'layers':[" + LAYER + "]}";
        Map<?, ?> result = (Map<?, ?>) run("com.merlab.signals.nn.trainer.BackpropMLPTrainer", null, null,
                action("trainWithErrors", "{'initialProcessor':" + network + ",'data':" + CLASSES
                        + ",'epochs':60,'learningRate':0.05}")).results().get(0).value();
        assertEquals(run(PACKAGE + "MultiLayerPerceptronProcessor", null, network, train(null, CLASSES, "data", 1))
                .results().get(0).errors(), result.get("epochErrors"));
    }

    private static String problem(String algorithm, String params, Action action) {
        return assertThrows(ValidationFailedException.class, () -> run(algorithm, null, params, action)).details().get(0)
                .toString();
    }

    @Test
    void whereItWouldChangeTheResultItIsRefused() {
        String network = PACKAGE + "MultiLayerPerceptronProcessor";
        assertTrue(problem(network, "{'layers':[" + LAYER + "]}", train(null, CLASSES, "data", 0))
                .contains("must be at least 1"));
        String forest = problem("com.merlab.signals.ml.RandomForestProcessor", null, train(null, CLASSES, "data", 10));
        assertTrue(forest.contains("actions[0].errorEvery") && forest.contains("training in parts would give another"),
                forest);
        assertTrue(problem("com.merlab.signals.ml.KMeansProcessor2", "{'k':2,'maxIters':9,'seed':1}",
                new Action("fit", json("{'inputs':[[1],[2]]}"), null, null, 5)).contains("only for an algorithm with a"));
        assertEquals(14, Trainers.STEADY.size());
        assertEquals(Set.of(), Trainers.STEADY.stream().map(Class::getSimpleName).filter(name -> name.contains("Turing"))
                .collect(Collectors.toSet()));
    }
}
