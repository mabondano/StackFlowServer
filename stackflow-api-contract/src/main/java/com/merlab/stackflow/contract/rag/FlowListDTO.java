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
package com.merlab.stackflow.contract.rag;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Response of {@code GET /rag/flows}: the names of the flows registered in the engine (Pegasus
 * {@code listFlows()}), sorted. Not paged.
 *
 * <p>Example: {@code {"flows":["diagnostic-smoke","full-rag","simple-qa"]}}</p>
 *
 * @param flows flow names, sorted
 */
public record FlowListDTO(
        @NotNull List<@NotBlank String> flows) {

    /** Whether a flow with this name exists. */
    public boolean contains(String flow) {
        return flows != null && flow != null && flows.contains(flow);
    }
}
