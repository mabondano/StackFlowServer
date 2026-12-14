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

import com.merlab.stackflow.storage.entity.StoredFiles;
import java.util.List;

/** The metadata of the stored files (F1.1). */
public interface StoredFileDao {

    /** The file, or {@code null}. */
    StoredFiles findById(Long id);

    /** All files, ordered by id. */
    List<StoredFiles> findAll();

    /** The files of one user, ordered by id. */
    List<StoredFiles> findByOwner(Long userId);

    /** How many rows point to the same bytes: the bytes on disk may only go with the last one. */
    long countBySha256(String sha256);

    /** Stores a new file; afterwards it has its id and {@code createdAt}. */
    void save(StoredFiles file);

    /** Deletes the row; the bytes on disk are the business of the service. */
    void delete(StoredFiles file);

    /** Before a user is deleted: the files stay, without an owner, like the signals and the jobs. */
    void keepWithoutOwner(Long userId);
}
