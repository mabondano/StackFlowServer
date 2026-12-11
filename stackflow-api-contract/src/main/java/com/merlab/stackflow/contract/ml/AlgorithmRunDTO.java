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
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;

/**
 * Body of {@code POST /ml/algorithms/{id}/runs}: runs one algorithm of the catalog.
 *
 * <p>ML runs are asynchronous by default (DISENO_REST_UNIFICADO, O4): the server answers {@code 202} with
 * {@code Location: /jobs/{jobId}} and the result is an {@link AlgorithmResultDTO} in
 * {@code /jobs/{jobId}/result}. With {@code mode = "sync"} a short run answers {@code 200} with the
 * {@link AlgorithmResultDTO} directly. A {@code ?mode=} query parameter, if given, wins over this field.</p>
 *
 * <p>First the algorithm is created, then the actions are done in this order (DA-012). All names are the ones of the Java
 * code of MerLabCore; {@code GET /ml/algorithms/{id}} lists them.</p>
 *
 * <p>Example: {@code {"params":{"k":2,"maxIters":100,"seed":42},"actions":[{"name":"fit",
 * "data":{"inputs":[[1.0,2.0],[8.0,9.0]]}}],"mode":"sync"}}</p>
 *
 * @param params  what it needs to be created; optional if it needs nothing
 * @param create  another way to create it, such as {@code randomModel}; optional
 * @param actions what it has to do; optional
 * @param mode    {@code sync} or {@code async}; optional, {@code async} when missing
 */
public record AlgorithmRunDTO(
        Map<String, Object> params,
        String create,
        List<@NotNull @Valid AlgorithmActionDTO> actions,
        @Pattern(regexp = "sync|async") String mode) {

    /** Whether the client asked for a synchronous run. */
    public boolean synchronous() {
        return "sync".equals(mode);
    }
}
