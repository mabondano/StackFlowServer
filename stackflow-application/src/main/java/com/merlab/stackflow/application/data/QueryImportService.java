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
package com.merlab.stackflow.application.data;

import java.util.function.BooleanSupplier;

/** The rows of a query on an external database as a new dataset (F4.4, job {@code DATA_IMPORT}). */
public interface QueryImportService {

    /** Most rows one import may bring ({@code DataImportQueryDTO.MAX_ROWS}). */
    int MAX_ROWS = 5_000_000;

    /** Seconds a query may run. */
    int QUERY_SECONDS = 600;

    /** A query that starts with SELECT or WITH ({@code DataImportQueryDTO.READ_QUERY_PATTERN}). */
    String READ_QUERY = "(?is)\\s*(select|with)\\b.*";

    /**
     * Runs the query in a read-only transaction, reading the rows in chunks, and stores them as a dataset. Numbers
     * stay, true and false become 1 and 0, dates and times milliseconds since 1970 (UTC), NULL NaN; a text that is no
     * number stops the import.
     *
     * @param cancelled asked between chunks; true ends the import without a dataset
     * @return the reference of the new dataset, such as {@code dataset:7}
     */
    String run(String username, boolean admin, long connectionId, String query, String datasetName, int maxRows,
            BooleanSupplier cancelled);
}
