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
package com.merlab.stackflow.contract.pipeline;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * The version of a pipeline that runs (table {@code pipeline_current_version} of v1).
 *
 * <p>Body and response of {@code PUT /projects/{id}/pipeline/current-version}, and response of the matching
 * {@code GET}. In the body only {@code version} is read; a version that does not exist is a 404. Going back to
 * an older version is allowed: it does not delete the newer ones.</p>
 *
 * <p>Example: {@code {"projectId":4,"version":2}}</p>
 *
 * @param projectId project of the pipeline; {@code null} in a request (it is in the path)
 * @param version   version to run, from 1
 */
public record CurrentVersionDTO(
        @Positive Long projectId,
        @NotNull @Min(1) Integer version) {

    /** A request body. */
    public static CurrentVersionDTO of(int version) {
        return new CurrentVersionDTO(null, version);
    }
}
