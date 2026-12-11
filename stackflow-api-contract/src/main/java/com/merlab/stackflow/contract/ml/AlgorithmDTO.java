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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;

/**
 * One algorithm of the MerLabCore catalog ({@code GET /ml/algorithms}, {@code GET /ml/algorithms/{id}}).
 *
 * <p>The public fields of MerLabCore's {@code AlgorithmDescriptor} (as {@code AlgorithmResponse} in
 * DISENO_CLASES_REST §3.2). Internal fields ({@code implementationClass}, {@code exampleClass},
 * {@code cliRoute}) are not exposed.</p>
 *
 * <p>Example: {@code {"id":"com.merlab.signals.ml.KMeansProcessor2","aliases":[],"displayName":"KMeansProcessor2",
 * "category":"ml","description":"MerLabCore ml component: KMeansProcessor2","status":"IMPLEMENTED",
 * "parameters":[],"executable":false}}</p>
 *
 * @param id          full name of the class, used in {@code /ml/algorithms/{id}}; for a demo its key
 * @param aliases     other names that find it; may be empty
 * @param displayName readable name
 * @param category    catalog category
 * @param description what it does
 * @param status      {@code IMPLEMENTED}, {@code INFRASTRUCTURE_ONLY} or {@code EXPERIMENTAL}
 * @param parameters  names of the parameters a run may set; may be empty
 * @param executable  whether this server can run it; algorithms from step E4.7 on
 */
public record AlgorithmDTO(
        @NotBlank String id,
        @NotNull List<@NotBlank String> aliases,
        @NotBlank String displayName,
        @NotBlank String category,
        @NotBlank String description,
        @NotBlank @Pattern(regexp = "IMPLEMENTED|INFRASTRUCTURE_ONLY|EXPERIMENTAL") String status,
        @NotNull List<@NotBlank String> parameters,
        boolean executable) {
}
