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

import java.util.Map;

/**
 * Output of an algorithm or example run (the {@code MlRunResult} of DISENO_CLASES_REST §3.4, the
 * {@code MlRunResponse} of §3.2): the body of a synchronous run and the {@code result} of an ML job in
 * {@code /jobs/{jobId}/result}.
 *
 * <p>Example: {@code {"success":true,"consoleOutput":"k=3 converged after 12 iterations",
 * "metrics":{"inertia":12.5,"iterations":12}}}</p>
 *
 * @param success       whether the run produced a valid result
 * @param consoleOutput text the algorithm printed; optional
 * @param chartHtml     chart as HTML (Plotly); optional
 * @param metrics       named numeric or text results (e.g. {@code inertia}, {@code accuracy}); optional
 */
public record AlgorithmResultDTO(
        boolean success,
        String consoleOutput,
        String chartHtml,
        Map<String, Object> metrics) {
}
