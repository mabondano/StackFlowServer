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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.signals.core.Signal;
import com.merlab.signals.ml.KMeansProcessor2;
import com.merlab.stackflow.adapter.merlabcore.MerLabCoreAdapter;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmRun.Action;
import com.merlab.stackflow.domain.ml.AlgorithmShape.Call;
import com.merlab.stackflow.domain.ml.AlgorithmShape.Input;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link AlgorithmEngine} with the real MerLabCore, through its adapter (E4.7). */
class AlgorithmEngineTest {

    private static final String ML = "com.merlab.signals.ml.";
    private static final String K_MEANS = ML + "KMeansProcessor2";
    private static final String POINTS = "{'inputs':[[1.0,2.0],[1.1,1.9],[8.0,9.0],[8.2,9.1]]}";
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    @SuppressWarnings("unchecked")
    static Map<String, Object> json(String text) {
        try {
            return text == null ? null : new ObjectMapper().readValue(text.replace('\'', '"'), Map.class);
        } catch (java.io.IOException e) {
            throw new IllegalArgumentException(text, e);
        }
    }

    static Action action(String name, String data) {
        return Action.of(name, json(data));
    }

    static AlgorithmOutcome run(String algorithm, String create, String params, Action... actions) {
        AlgorithmRun run = new AlgorithmRun(algorithm, create, json(params), List.of(actions));
        MERLAB_CORE.checkAlgorithm(run); // what runs also passes the check
        return MERLAB_CORE.runAlgorithm(run);
    }

    /** The same as the direct call in Java, with the same data and the same seed. */
    @Test
    void kMeans() {
        AlgorithmOutcome outcome = run(K_MEANS, null, "{'k':2,'maxIters':100,'seed':42}", action("fit", POINTS));

        KMeansProcessor2 direct = new KMeansProcessor2(2, 100, 42);
        direct.fit(List.of(signal(1.0, 2.0), signal(1.1, 1.9), signal(8.0, 9.0), signal(8.2, 9.1)));
        assertEquals(Arrays.stream(direct.getLabels()).boxed().toList(), outcome.state().get("labels"));
        assertEquals(direct.getCentroids().stream().map(one -> Arrays.stream(one).boxed().toList()).toList(),
                outcome.state().get("centroids"));
        assertEquals(1, outcome.results().size());
        assertEquals("fit", outcome.results().get(0).name());
        assertEquals(null, outcome.results().get(0).value());
    }

    private static Signal signal(double... values) {
        return new Signal(new ArrayList<>(Arrays.stream(values).boxed().toList()));
    }

    @Test
    void saysWhatItNeeds() {
        assertEquals(List.of(new Call("new", List.of(new Input("k", "integer"), new Input("maxIters", "integer"),
                new Input("seed", "integer")))), MERLAB_CORE.describeAlgorithm(K_MEANS).create());
        assertEquals(List.of(new Call("fit", List.of(new Input("inputs", "list of signals")))),
                MERLAB_CORE.describeAlgorithm(K_MEANS).actions());
    }

    /** RandomForestTrainer trains it; the user does not have to know. */
    @Test
    void anotherClassTrains() {
        AlgorithmOutcome outcome = run(ML + "RandomForestProcessor", null,
                "{'treeCount':5,'maxDepth':3,'minSamplesSplit':2,'seed':42}",
                action("train", "{'data':{'inputs':[[1,1],[1,2],[8,8],[9,8]],'targets':[[0],[0],[1],[1]]},"
                        + "'epochs':1,'learningRate':0.1}"),
                action("predict", "{'features':[8.5,8]}"));
        assertEquals(List.of(1.0), outcome.results().get(1).value());
        assertTrue(MERLAB_CORE.describeAlgorithm(ML + "RandomForestProcessor").actions().stream()
                .anyMatch(call -> call.name().equals("train") && call.inputs().get(0).type().contains("inputs")));
    }

    /** A neural network, given layer by layer, learns XOR. */
    @Test
    void classesInsideOthers() {
        AlgorithmOutcome outcome = run("com.merlab.signals.nn.processor.MultiLayerPerceptronProcessor", null,
                "{'layers':[{'weights':[[0.5,-0.4],[0.3,0.8],[-0.6,0.5]],'biases':[0.1,-0.1,0.2],'activation':'TANH'},"
                        + "{'weights':[[0.7,0.2,-0.3]],'biases':[0.0],'activation':'SIGMOID'}]}",
                action("train", "{'data':{'inputs':[[0,0],[0,1],[1,0],[1,1]],'targets':[[0],[1],[1],[0]]},"
                        + "'epochs':5000,'learningRate':0.5}"),
                action("predict", "{'features':[0,1]}"), action("predict", "{'features':[1,1]}"));
        assertTrue((double) ((List<?>) outcome.results().get(1).value()).get(0) > 0.9);
        assertTrue((double) ((List<?>) outcome.results().get(2).value()).get(0) < 0.1);
        Map<?, ?> layer = (Map<?, ?>) ((List<?>) outcome.state().get("layers")).get(0);
        assertEquals("TANH", layer.get("activation"));
        assertEquals(3, ((List<?>) layer.get("weights")).size());
    }

    @Test
    void createdByAStaticMethod() {
        AlgorithmOutcome outcome = run(ML + "BigGANProcessor", "randomModel", "{'noiseSize':2,'classCount':2,"
                + "'embeddingSize':2,'outputSize':3,'truncation':0.8,'seed':1,'scale':0.5}",
                action("sample", "{'seed':3,'classIndex':1}"));
        assertArrayEquals(new double[] {0.16164698183426407, -0.3431730520720307, -0.08800099262591957},
                ((List<?>) outcome.results().get(0).value()).stream().mapToDouble(one -> (double) one).toArray());
    }

    @Test
    void onlyAFunction() {
        AlgorithmOutcome outcome = run("com.merlab.signals.core.StatisticalProcessor", null, null,
                action("movingAverage", "{'input':[1,2,3,4,5],'window':3}"));
        assertEquals(List.of(2.0, 3.0, 4.0), outcome.results().get(0).value());
    }

    private static ErrorDetail problem(String params, Action... actions) {
        AlgorithmRun run = new AlgorithmRun(K_MEANS, null, json(params), List.of(actions));
        return assertThrows(ValidationFailedException.class, () -> MERLAB_CORE.checkAlgorithm(run)).details().get(0);
    }

    @Test
    void errorsSayWhere() {
        String good = "{'k':2,'maxIters':100,'seed':42}";
        assertEquals(new ErrorDetail("params", "needs [k, maxIters, seed], got [k]"), problem("{'k':2}"));
        assertEquals(new ErrorDetail("params.k", "must be a whole number from -2147483648 to 2147483647"),
                problem("{'k':2.5,'maxIters':100,'seed':42}"));
        assertEquals(new ErrorDetail("params.k", "must be a whole number"), problem("{'k':'2','maxIters':1,'seed':4}"));
        assertEquals(new ErrorDetail("actions[0].name", "there is no train; possible: [fit]"),
                problem(good, action("train", "{}")));
        assertEquals(new ErrorDetail("actions[1].data", "needs [inputs], got [input]"),
                problem(good, action("fit", POINTS), action("fit", "{'input':[]}")));
        assertEquals(new ErrorDetail("actions[0].data.inputs[1][0]", "must be a number"),
                problem(good, action("fit", "{'inputs':[[1],['x']]}")));
        AlgorithmRun tooMany = new AlgorithmRun(K_MEANS, null, json("{'k':9,'maxIters':100,'seed':42}"),
                List.of(action("fit", POINTS)));
        assertEquals("actions[0]: k must not exceed sample count", assertThrows(UnprocessableResultException.class,
                () -> MERLAB_CORE.runAlgorithm(tooMany)).getMessage());
    }
}
