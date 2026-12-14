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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.signals.core.Signal;
import com.merlab.signals.data.DataSet;
import com.merlab.signals.ml.KMeansProcessor2;
import com.merlab.signals.nn.processor.ActivationFunctions;
import com.merlab.signals.nn.processor.Layer;
import com.merlab.signals.nn.processor.MultiLayerPerceptronProcessor;
import com.merlab.signals.nn.trainer.BackpropMLPTrainer;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.ml.AlgorithmExamples;
import com.merlab.stackflow.contract.ml.AlgorithmResultDTO;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/**
 * An algorithm over REST gives the same numbers as the direct call in Java, all digits of them, and enough of them to
 * draw (E4.11, DA-010). The requests are the examples of Swagger UI.
 */
class AlgorithmRunIT extends AbstractStackflowIT {

    private static final ObjectMapper JSON = new ObjectMapper();

    private static AlgorithmResultDTO run(String id, String body) throws Exception {
        HttpResponse<String> answer = sendJson("POST",
                ApiPaths.API_BASE + ApiPaths.Ml.RESOURCE + "/algorithms/" + id + "/runs", body);
        assertEquals(200, answer.statusCode(), answer.body());
        return JSON.readValue(answer.body(), AlgorithmResultDTO.class);
    }

    private static Signal signal(double... values) {
        return new Signal(new ArrayList<>(list(values)));
    }

    private static List<Double> list(double... values) {
        return Arrays.stream(values).boxed().toList();
    }

    /** All of Swagger; from E6 on, each one is also compared with the direct call in Java. */
    @Test
    void everyExample() throws Exception {
        for (AlgorithmExamples.Example example : AlgorithmExamples.ALL) {
            AlgorithmResultDTO result = run(example.id(), example.body().replace("http://localhost:8090/stackflow", baseUrl));
            assertTrue(result.success(), example.name());
            DirectAlgorithms.compare(example, JSON.writeValueAsString(result));
        }
    }

    /**
     * Several requests at once (E32.4): all of Swagger on 8 threads gives the same numbers as Java directly, so every
     * algorithm takes parallel requests. The demos go one after another ({@code DemosIT}).
     */
    @Test
    void examplesAtTheSameTime() throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(8);
        try {
            List<Future<?>> runs = new ArrayList<>();
            for (AlgorithmExamples.Example example : AlgorithmExamples.ALL) {
                runs.add(threads.submit(() -> {
                    AlgorithmResultDTO result = run(example.id(),
                            example.body().replace("http://localhost:8090/stackflow", baseUrl));
                    assertTrue(result.success(), example.name());
                    DirectAlgorithms.compare(example, JSON.writeValueAsString(result));
                    return null;
                }));
            }
            for (Future<?> run : runs) {
                run.get(5, TimeUnit.MINUTES);
            }
        } finally {
            threads.shutdownNow();
        }
    }

    /** To draw the points by group: the group of each one, and the centers. */
    @Test
    void kMeans() throws Exception {
        AlgorithmResultDTO result = run(AlgorithmExamples.K_MEANS_ID, AlgorithmExamples.K_MEANS);

        KMeansProcessor2 direct = new KMeansProcessor2(2, 100, 42);
        direct.fit(List.of(signal(1.0, 2.0), signal(1.1, 1.9), signal(8.0, 9.0), signal(8.2, 9.1)));
        assertEquals(Arrays.stream(direct.getLabels()).boxed().toList(), result.state().get("labels"));
        assertEquals(direct.getCentroids().stream().map(AlgorithmRunIT::list).toList(), result.state().get("centroids"));
    }

    /** To draw the error curve and real against predicted. */
    @Test
    void aNetworkLearnsXor() throws Exception {
        AlgorithmResultDTO result = run(AlgorithmExamples.MLP_ID, AlgorithmExamples.MLP);

        MultiLayerPerceptronProcessor direct = new BackpropMLPTrainer().train(new MultiLayerPerceptronProcessor(List.of(
                new Layer(new double[][] {{0.5, -0.4}, {0.3, 0.8}, {-0.6, 0.5}}, new double[] {0.1, -0.1, 0.2},
                        ActivationFunctions.TANH),
                new Layer(new double[][] {{0.7, 0.2, -0.3}}, new double[] {0.0}, ActivationFunctions.SIGMOID))),
                new DataSet(List.of(signal(0, 0), signal(0, 1), signal(1, 0), signal(1, 1)),
                        List.of(signal(0), signal(1), signal(1), signal(0))), 5000, 0.5);
        assertEquals(direct.predict(signal(0, 1)).getValues(), result.results().get(1).value());
        assertEquals(direct.predict(signal(1, 1)).getValues(), result.results().get(2).value());

        List<Double> errors = result.results().get(0).errors();
        assertEquals(10, errors.size());
        assertTrue(errors.get(9) < errors.get(0) && errors.get(9) < 0.01, errors.toString());
    }
}
