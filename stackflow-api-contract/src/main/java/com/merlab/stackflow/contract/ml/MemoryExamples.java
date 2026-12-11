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

/** The requests of {@link AlgorithmExamples} for networks with a memory and energy networks (E15). */
final class MemoryExamples {

    private static final String PROCESSOR = "com.merlab.signals.nn.processor.";
    private static final String TRAINER = "com.merlab.signals.nn.trainer.";
    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E15.1
            new Example(ML + "HopfieldProcessor",
                    "it repairs a damaged pattern; the known one has less energy", """
                    {"params":{},
                     "actions":[
                       {"name":"fit","data":{"patterns":[[1,1,1,1,-1,-1,-1,-1],[1,-1,1,-1,1,-1,1,-1]]}},
                       {"name":"recall","data":{"input":[1,1,1,-1,-1,-1,-1,-1],"maxIterations":10}},
                       {"name":"energy","data":{"state":[1,1,1,-1,-1,-1,-1,-1]}},
                       {"name":"energy","data":{"state":[1,1,1,1,-1,-1,-1,-1]}}],
                     "mode":"sync"}""")
    );

    private MemoryExamples() {
    }
}
