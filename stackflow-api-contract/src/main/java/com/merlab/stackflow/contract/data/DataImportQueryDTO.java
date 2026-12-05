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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /db-connections/{id}/import}: runs a query on the external database and stores the rows
 * as a new dataset. The server answers {@code 202} with a {@code DATA_IMPORT} job.
 *
 * <p>Only reading queries are accepted: the text must start with {@code SELECT} or {@code WITH}. This is a
 * first filter, not the protection: the server also runs the query in a read-only transaction with a
 * timeout.</p>
 *
 * <p>Example: {@code {"query":"SELECT time, bid, ask FROM ticks WHERE symbol = 'EURUSD'",
 * "datasetName":"EURUSD ticks","maxRows":500000}}</p>
 *
 * @param query       SQL query, at most 10 000 characters
 * @param datasetName name of the dataset to create, at most 150 characters
 * @param maxRows     most rows to import, 1 to {@value #MAX_ROWS}; optional, {@value #DEFAULT_MAX_ROWS} when missing
 */
public record DataImportQueryDTO(
        @NotBlank @Size(max = 10_000) @Pattern(regexp = READ_QUERY_PATTERN) String query,
        @NotBlank @Size(max = 150) String datasetName,
        @Min(1) @Max(MAX_ROWS) Integer maxRows) {

    /** A query that starts (after spaces and line breaks) with SELECT or WITH, in any case. */
    public static final String READ_QUERY_PATTERN = "(?is)\\s*(select|with)\\b.*";

    /** Rows imported when {@code maxRows} is not given. */
    public static final int DEFAULT_MAX_ROWS = 100_000;

    /** Most rows one import may bring. */
    public static final int MAX_ROWS = 5_000_000;

    /** {@code maxRows}, or {@link #DEFAULT_MAX_ROWS} when not given. */
    public int maxRowsOrDefault() {
        return maxRows == null ? DEFAULT_MAX_ROWS : maxRows;
    }
}
