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
package com.merlab.stackflow.domain.pipeline;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * One step of a pipeline (GSM2.1, DISENO_GSM §2).
 *
 * @param kind      what it does
 * @param operation what it runs or uses: a reference, an RPN expression, the id of an algorithm or a place to store
 * @param params    options by name, in their order; empty if it has none
 */
public record PipelineStep(StepKind kind, String operation, Map<String, Object> params) {

    public PipelineStep {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(operation, "operation");
        params = params == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(params));
    }

    /** A step without options. */
    public static PipelineStep of(StepKind kind, String operation) {
        return new PipelineStep(kind, operation, null);
    }
}
