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
package com.merlab.stackflow.contract.common;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.Map;

/**
 * Body of {@code GET /info}: what this StackFlowServer installation is and what it offers.
 *
 * <p>Clients such as FlowScope read {@code engines} to hide features whose engine is not installed
 * (DISENO_REVISION_2 §8).</p>
 *
 * <p>Example:</p>
 * <pre>{"version":"2.0.0-SNAPSHOT","buildTime":"2026-12-05T10:15:00Z",
 *  "engines":{"merlabcore":"UP","pegasus":"NOT_INSTALLED","modelforge":"NOT_INSTALLED"},
 *  "counts":{"rpnOperations":41,"algorithms":313,"examples":269}}</pre>
 *
 * @param version   application version (from the build)
 * @param buildTime build time as ISO-8601 text; optional
 * @param engines   engine name to status: {@code UP}, {@code DEGRADED}, {@code DOWN} or {@code NOT_INSTALLED}
 * @param counts    named counters, e.g. {@code rpnOperations}, {@code algorithms}, {@code useCases}
 */
public record InfoDTO(
        @NotBlank String version,
        String buildTime,
        Map<@NotBlank String, @NotBlank @Pattern(regexp = "UP|DEGRADED|DOWN|NOT_INSTALLED") String> engines,
        Map<@NotBlank String, @PositiveOrZero Long> counts) {
}
