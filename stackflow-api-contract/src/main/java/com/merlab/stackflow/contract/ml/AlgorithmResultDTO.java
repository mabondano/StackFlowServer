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

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * Output of an algorithm or example run (the {@code MlRunResult} of DISENO_CLASES_REST §3.4, the
 * {@code MlRunResponse} of §3.2): the body of a synchronous run and the {@code result} of an ML job in
 * {@code /jobs/{jobId}/result}.
 *
 * <p>A demo gives {@code consoleOutput} and perhaps {@code chartHtml}; an algorithm gives {@code results} and
 * {@code state}, only numbers, texts and lists (DA-010, DA-012).</p>
 *
 * <p>Example: {@code {"success":true,"results":[{"name":"fit"}],"state":{"labels":[1,1,0,0],
 * "centroids":[[8.1,9.05],[1.05,1.95]]}}}</p>
 *
 * @param success       whether the run produced a valid result
 * @param consoleOutput text a demo printed; optional
 * @param chartHtml     chart of a demo as HTML (Plotly); optional
 * @param results       what each action of an algorithm gave back, in the same order; optional
 * @param state         what can be read from the algorithm at the end, such as its centroids; optional
 * @param saved         references to the signals that it was asked to store, such as {@code signal:12}; optional
 */
public record AlgorithmResultDTO(
        boolean success,
        String consoleOutput,
        String chartHtml,
        List<@Valid AlgorithmActionResultDTO> results,
        Map<String, Object> state,
        List<@NotNull String> saved) {

    /** Nothing saved. */
    public AlgorithmResultDTO(boolean success, String consoleOutput, String chartHtml,
            List<AlgorithmActionResultDTO> results, Map<String, Object> state) {
        this(success, consoleOutput, chartHtml, results, state, null);
    }
}
