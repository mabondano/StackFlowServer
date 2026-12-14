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
package com.merlab.stackflow.contract.data;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

/**
 * One page of the rows of a dataset: {@code GET /datasets/{id}/data?offset=&limit=} (F2.4). Like
 * {@link SignalDataPageDTO}, at most {@value #MAX_ROWS} rows per page, {@value #DEFAULT_ROWS} by default.
 *
 * <p>Example: {@code {"datasetId":3,"offset":0,"limit":2,"total":8760,"columns":["open","close"],
 * "rows":[[1.0841,1.0846],[1.0846,1.0839]]}}</p>
 *
 * @param datasetId dataset id
 * @param offset    index of the first row in this page
 * @param limit     page size that was asked for
 * @param total     number of rows of the whole dataset
 * @param columns   column names, in order
 * @param rows      the rows, at most {@code limit}; each has one value for each column
 */
public record DatasetRowsPageDTO(
        @Positive long datasetId,
        @PositiveOrZero long offset,
        @Min(1) @Max(MAX_ROWS) int limit,
        @PositiveOrZero long total,
        @NotNull List<String> columns,
        @NotNull List<List<Double>> rows) {

    /** Page size used when the request does not give one. */
    public static final int DEFAULT_ROWS = 1_000;

    /** Largest page of rows a client may request. */
    public static final int MAX_ROWS = 10_000;
}
