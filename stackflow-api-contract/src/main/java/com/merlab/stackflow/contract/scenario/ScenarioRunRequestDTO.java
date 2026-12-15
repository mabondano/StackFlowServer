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
package com.merlab.stackflow.contract.scenario;

import jakarta.validation.constraints.Pattern;

/**
 * Body of {@code POST /scenarios/{id}/runs} (DISENO_GSM §6). The answer is an {@code ML_SCENARIO} job.
 *
 * <p>Example: {@code {"revision":"LATEST"}}</p>
 *
 * @param revision {@code FIXED} runs the version of the scenario, {@code LATEST} the one in use in the project;
 *                 {@code FIXED} when missing
 */
public record ScenarioRunRequestDTO(
        @Pattern(regexp = REVISION_PATTERN) String revision) {

    /** The version kept in the scenario. */
    public static final String FIXED = "FIXED";

    /** The version that is in use in the project when it runs. */
    public static final String LATEST = "LATEST";

    /** Accepts exactly one revision. */
    public static final String REVISION_PATTERN = "FIXED|LATEST";

    /** {@code revision}, or {@link #FIXED} when not given. */
    public String revisionOrDefault() {
        return revision == null ? FIXED : revision;
    }
}
