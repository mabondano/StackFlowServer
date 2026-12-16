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

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * A model ({@code /models}; table {@code models} of v1), local or remote (DISENO_REVISION_2 §8).
 *
 * <ul>
 *   <li>{@code MERLABCORE}: a classic MerLabCore algorithm ({@code algorithm} is an id of
 *       {@code GET /ml/algorithms}); trained and used on this server.</li>
 *   <li>{@code MODELFORGE}: trained on the Mac mini by ModelForge ({@code MODELFORGE_TRAIN} job) and used
 *       through its remote API, never on this PC; {@code algorithm} is a ModelForge model type.</li>
 * </ul>
 *
 * <p>Used in requests and responses. {@code POST /models} and {@code PUT /models/{id}} read {@code name},
 * {@code description}, {@code origin} and {@code algorithm}; {@code origin} cannot change later (409).
 * {@code status}, {@code version} and {@code metrics} are set by the server after each training.</p>
 *
 * <p>Example: {@code {"id":2,"name":"EURUSD regimes","origin":"MERLABCORE",
 * "algorithm":"com.merlab.signals.ml.KMeansProcessor2",
 * "status":"READY","version":3,"metrics":{"inertia":12.4,"silhouette":0.61},"createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id          model id; {@code null} in a request
 * @param name        name, at most 150 characters
 * @param description free text, at most 4000 characters; optional
 * @param origin      {@code MERLABCORE} or {@code MODELFORGE}
 * @param algorithm   algorithm or model type, at most 100 characters
 * @param status      {@code CREATED}, {@code TRAINING}, {@code READY} or {@code FAILED}; only in responses
 * @param version     number of the last successful training, from 1; {@code null} until then
 * @param metrics     named numbers of the last training; optional
 * @param createdAt   when it was created (ISO-8601); only in responses
 */
public record ModelDTO(
        @Positive Long id,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 4_000) String description,
        @NotBlank @Pattern(regexp = ORIGIN_PATTERN) String origin,
        @NotBlank @Size(max = 100) String algorithm,
        @Pattern(regexp = STATUS_PATTERN) String status,
        @Min(1) Integer version,
        Map<String, Double> metrics,
        String createdAt) {

    /** Where a model is trained and used. */
    public static final String ORIGIN_PATTERN = "MERLABCORE|MODELFORGE";

    /** Life of a model: defined, being trained, usable, last training failed. */
    public static final String STATUS_PATTERN = "CREATED|TRAINING|READY|FAILED";

    /** A request body. */
    public static ModelDTO request(String name, String origin, String algorithm) {
        return new ModelDTO(null, name, null, origin, algorithm, null, null, null, null);
    }

    /** Whether it can predict: a training has succeeded at least once. */
    public boolean usable() {
        return version != null;
    }

    /** Whether it runs remotely on ModelForge. */
    public boolean remote() {
        return "MODELFORGE".equals(origin);
    }
}
