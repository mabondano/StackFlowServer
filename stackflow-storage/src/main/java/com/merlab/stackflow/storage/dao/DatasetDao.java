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
package com.merlab.stackflow.storage.dao;

import com.merlab.stackflow.storage.entity.Datasets;
import java.util.List;

/** Datasets and their rows (F2.2). */
public interface DatasetDao {

    /** The dataset without its rows, or {@code null}. */
    Datasets findById(Long id);

    /** All datasets, ordered by id. */
    List<Datasets> findAll();

    /** The datasets of one user, ordered by id. */
    List<Datasets> findByUser(Long userId);

    /**
     * Stores a new dataset with its rows; afterwards it has its id and {@code createdAt}.
     *
     * @param rows every row has one value for each column of the dataset
     */
    void save(Datasets dataset, List<List<Double>> rows);

    /** Stores the changes of name, source and metadata. */
    void update(Datasets dataset);

    /** Deletes the dataset and its rows. */
    void delete(Datasets dataset);

    /**
     * Rows from {@code offset} on, at most {@code limit}. Reads only the blocks of {@code dataset_data} that hold them.
     *
     * @param columns the number of columns of the dataset
     */
    List<List<Double>> rows(Long datasetId, int columns, long offset, int limit);

    /** Before a user is deleted: the datasets stay, without an owner, like the signals. */
    void keepWithoutOwner(Long userId);
}
