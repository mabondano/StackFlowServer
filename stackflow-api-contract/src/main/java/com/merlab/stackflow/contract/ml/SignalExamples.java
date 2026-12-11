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

/** The requests of {@link AlgorithmExamples} for signals (E6): create, process and measure them. */
final class SignalExamples {

    private static final String CORE = "com.merlab.signals.core.";

    static final List<Example> ALL = List.of(
            // E6.1
            new Example(CORE + "SignalGenerator", "two sine waves in 16 values", """
                    {"params":{"type":"SINEALL","size":16,"amplitude":2,"frequency":2,"phase":0,"normalizeToPercent":false,
                       "deltaPos":0,"level":0,"filePath":""},
                     "actions":[{"name":"getSignal"}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalGenerator shapes", "every shape it knows, one after the other", """
                    {"params":{},
                     "actions":[
                       {"name":"generateSine","data":{"size":8,"amplitude":1,"frequency":1}},
                       {"name":"generateSineWave","data":{"length":8,"amplitude":1,"phase":0}},
                       {"name":"generateSineWave2","data":{"length":8,"amplitude":1,"phase":1.5}},
                       {"name":"generateSineAll","data":{"size":8,"amplitude":1,"frequency":1,"phase":0,
                         "normalizeToPercent":true}},
                       {"name":"generateSquare","data":{"size":8,"amplitude":1,"frequency":1}},
                       {"name":"generateTriangle","data":{"size":8,"amplitude":1,"frequency":1}},
                       {"name":"generateSawtooth","data":{"size":8,"amplitude":3.5}},
                       {"name":"generateDelta","data":{"size":8,"position":2}},
                       {"name":"generateDC","data":{"size":8,"level":4.2}}],
                     "mode":"sync"}"""),
            new Example(CORE + "SignalGenerator noise", "noise; the same seed gives the same numbers", """
                    {"actions":[{"name":"generateWhiteNoise","data":{"size":10,"amplitude":0.5,"seed":42}}],
                     "mode":"sync"}""")
            // next signals
    );

    private SignalExamples() {
    }
}
