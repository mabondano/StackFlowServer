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
package com.merlab.stackflow.contract.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * Body of {@code POST /models/{id}/train}: trains a new version of the model. The server answers {@code 202}
 * with a job: {@code ML_ALGORITHM} on this server for a {@code MERLABCORE} model, {@code MODELFORGE_TRAIN} for a
 * {@code MODELFORGE} model (the job only sends the order to the Mac mini and follows it). While it runs the
 * model is {@code TRAINING}; a model already training gives 409.
 *
 * <p>{@code datasetRef} is the training data: a dataset, a signal or, for ModelForge, a stored file (e.g. an
 * archive of audio files). {@code algorithm} is optional; when given it must be the model's own (409
 * otherwise), so a client cannot train the wrong model by mistake. {@code params} are the algorithm's options,
 * as {@code GET /ml/algorithms} describes them for MerLabCore.</p>
 *
 * <p>Example: {@code {"datasetRef":"dataset:3","algorithm":"kmeans","params":{"k":3,"maxIterations":200}}}</p>
 *
 * @param datasetRef training data: {@code dataset:<id>}, {@code signal:<id>} or {@code file:<id>}
 * @param algorithm  the model's algorithm, as a check; optional, at most 100 characters
 * @param params     options of the training, at most {@value #MAX_PARAMS}; optional
 */
public record TrainRequestDTO(
        @NotBlank @Pattern(regexp = DATA_REF_PATTERN) String datasetRef,
        @Size(min = 1, max = 100) String algorithm,
        @Size(max = MAX_PARAMS) Map<String, Object> params) {

    /** A reference to training data: a dataset, a signal or a stored file. */
    public static final String DATA_REF_PATTERN = "(dataset|signal|file):[1-9][0-9]{0,18}";

    /** Most options in one request. */
    public static final int MAX_PARAMS = 100;

    /** A request without the algorithm check. */
    public static TrainRequestDTO of(String datasetRef, Map<String, Object> params) {
        return new TrainRequestDTO(datasetRef, null, params);
    }

    /** Kind of the training data: {@code dataset}, {@code signal} or {@code file}; {@code null} without a ref. */
    public String dataKind() {
        int colon = datasetRef == null ? -1 : datasetRef.indexOf(':');
        return colon < 0 ? null : datasetRef.substring(0, colon);
    }
}
