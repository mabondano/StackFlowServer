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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * A dataset: a table of named columns ({@code /datasets}, table {@code datasets}), e.g. OHLCV candles for
 * trading or features for an ML run. Referenced on the stack as {@code dataset:<id>}.
 *
 * <p>Datasets are created by {@code POST /datasets/import} (from a file), by {@code POST
 * /db-connections/{id}/import} (from an external database) or by a job; this DTO is the response of
 * {@code GET /datasets} and {@code GET /datasets/{id}}, and {@code PUT /datasets/{id}} reads only {@code name}.
 * The rows are exported with {@code GET /datasets/{id}/export?format=}.</p>
 *
 * <p>Example: {@code {"id":3,"name":"EURUSD H1","columns":["time","open","high","low","close","volume"],
 * "rows":8760,"format":"OHLCV_CSV","origin":"IMPORT","createdAt":"2026-12-05T12:00:00Z"}}</p>
 *
 * @param id        dataset id
 * @param name      dataset name, at most 150 characters
 * @param columns   column names, in order
 * @param rows      number of rows
 * @param format    format it was imported from ({@code CSV}, {@code OHLCV_CSV}, {@code JSON}, {@code HDF5});
 *                  {@code null} if it was not imported from a file
 * @param origin    {@code IMPORT} (from a file), {@code DB} (from an external database) or {@code JOB}
 *                  (written by a job, e.g. a pipeline or a RAG export)
 * @param createdAt creation time, ISO-8601 text
 */
public record DatasetDTO(
        @Positive long id,
        @NotBlank @Size(max = 150) String name,
        @NotNull List<@NotBlank String> columns,
        @PositiveOrZero long rows,
        @Pattern(regexp = "CSV|OHLCV_CSV|JSON|HDF5") String format,
        @NotBlank @Pattern(regexp = "IMPORT|DB|JOB") String origin,
        @NotBlank String createdAt) {
}
