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

/**
 * The requests of {@link AlgorithmExamples} for graphs (E23). The same graph in every example: 3 nodes with 2 values each,
 * and two edges, 0 to 1 and 1 to 2 (a node's neighbours are the nodes its edges point to).
 */
final class GraphExamples {

    private static final String ML = "com.merlab.signals.ml.";

    static final List<Example> ALL = List.of(
            // E23.1
    );

    private GraphExamples() {
    }
}
