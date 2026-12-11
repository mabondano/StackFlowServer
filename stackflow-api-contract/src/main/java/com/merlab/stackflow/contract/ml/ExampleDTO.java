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

/**
 * One demo of MerLabCore ({@code GET /ml/examples}). A demo shows how an algorithm works, always with its own data.
 *
 * <p>Example: {@code {"key":"KMeans","category":"Clustering",
 * "description":"K-Means clustering with centroids"}}</p>
 *
 * @param key         its name in {@code /ml/examples/{key}/runs}
 * @param category    group used for filtering
 * @param description what it shows
 */
public record ExampleDTO(@NotBlank String key, @NotBlank String category, @NotBlank String description) {
}
