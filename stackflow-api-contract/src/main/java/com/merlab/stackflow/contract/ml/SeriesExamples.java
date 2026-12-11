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
package com.merlab.stackflow.contract.ml;

import com.merlab.stackflow.contract.ml.AlgorithmExamples.Example;
import java.util.List;

/** The requests of {@link AlgorithmExamples} that work with values in time (E12). */
final class SeriesExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E12.1
            new Example(ML + "Arima110Processor",
                    "the next 3 prices; what it has learned is in the state", """
                    {"actions":[
                       {"name":"fit","data":{"series":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"forecast","data":{"horizon":3}}],
                     "mode":"sync"}"""),
            // E12.2
            new Example(ML + "ProphetStyleProcessor",
                    "a trend with a season that repeats every 4 values; the next 4", """
                    {"params":{"seasonalPeriod":4,"fourierOrder":1,"regularization":0.001},
                     "actions":[
                       {"name":"fit","data":{"series":[10,13,11,8,12,15,13,10,14,17,15,12]}},
                       {"name":"forecast","data":{"horizon":4}}],
                     "mode":"sync"}"""),
            // E12.3
            new Example(ML + "TemporalConvolutionalNetworkProcessor",
                    "two layers with known weights: each value only looks back, up to 4 values", """
                    {"params":{"kernels":[[[0.5,0.5]],[[-1,1]]],"biases":[[0],[0]],"dilations":[1,2],"activation":"IDENTITY"},
                     "actions":[
                       {"name":"predict","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}},
                       {"name":"predictAll","data":{"inputs":[[1,2,3,4],[4,3,2,1]]}}],
                     "mode":"sync"}"""),
            // E12.4
            new Example(ML + "Conv1DProcessor",
                    "only the rises from one price to the next; RELU turns the falls into 0", """
                    {"params":{"kernel":[-1,1],"bias":0,"stride":1,"activation":"RELU"},
                     "actions":[{"name":"apply","data":{"input":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}}],
                     "mode":"sync"}""")
    );

    private SeriesExamples() {
    }
}
