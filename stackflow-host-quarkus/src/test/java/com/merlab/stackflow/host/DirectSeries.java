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
import com.merlab.signals.ml.Arima110Processor;
import com.merlab.signals.ml.Conv1DProcessor;
import com.merlab.signals.ml.ProphetStyleProcessor;
import com.merlab.signals.ml.TemporalConvolutionalNetworkProcessor;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The part of {@link DirectAlgorithms} that works with values in time (E12). */
final class DirectSeries {

    /** Classes whose examples use every method. */
    static final List<String> COMPLETE = List.of(
            "com.merlab.signals.ml.Arima110Processor",
            "com.merlab.signals.ml.ProphetStyleProcessor",
            "com.merlab.signals.ml.TemporalConvolutionalNetworkProcessor",
            "com.merlab.signals.ml.Conv1DProcessor");

    private DirectSeries() {
    }

    static void addTo(Map<String, Supplier<List<Object>>> calls) {
        // E12.1
        calls.put("com.merlab.signals.ml.Arima110Processor", () ->
                results(null, new Arima110Processor().fit(prices()).forecast(3)));
        // E12.2
        calls.put("com.merlab.signals.ml.ProphetStyleProcessor", () ->
                results(null, new ProphetStyleProcessor(4, 1, 0.001)
                .fit(signal(10, 13, 11, 8, 12, 15, 13, 10, 14, 17, 15, 12)).forecast(4)));
        // E12.3
        calls.put("com.merlab.signals.ml.TemporalConvolutionalNetworkProcessor", () -> {
            TemporalConvolutionalNetworkProcessor network = new TemporalConvolutionalNetworkProcessor(
                    new double[][][] {{{0.5, 0.5}}, {{-1, 1}}}, new double[][] {{0}, {0}}, new int[] {1, 2},
                    TemporalConvolutionalNetworkProcessor.Activation.IDENTITY);
            return results(network.predict(prices()),
                    (Object) network.predictAll(new Signal[] {signal(1, 2, 3, 4), signal(4, 3, 2, 1)}));
        });
        // E12.4
        calls.put("com.merlab.signals.ml.Conv1DProcessor", () ->
                results(new Conv1DProcessor(new double[] {-1, 1}, 0, 1, Conv1DProcessor.Activation.RELU)
                .apply(prices())));
    }

    private static Signal prices() {
        return signal(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3);
    }
}
