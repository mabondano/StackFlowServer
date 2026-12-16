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

import com.merlab.stackflow.storage.entity.ModelFiles;
import com.merlab.stackflow.storage.entity.Models;
import java.util.List;

/** Models and the links to their files (H1.1). */
public interface ModelDao {

    /** @return {@code null} if there is none */
    Models findById(Long id);

    List<Models> findAll();

    List<Models> findByUser(Long userId);

    /** Inserts it; its id and the date of the database are set afterwards. */
    void save(Models model);

    void update(Models model);

    /** With the links to its files; the stored files stay. */
    void delete(Models model);

    /** The models stay when their user is deleted. */
    void keepWithoutOwner(Long userId);

    /** The files of the model, the oldest first. */
    List<ModelFiles> files(Long modelId);

    void saveFile(ModelFiles file);

    /** Reads it again; nobody else changes it before the end of the transaction (H2.2). */
    void lock(Models model);

    /** @return {@code false} if it is already {@code TRAINING}, or if there is none */
    boolean startTraining(Long id);

    /** What is {@code TRAINING} becomes {@code FAILED}; with {@code null} every model of this server. */
    void failTrainings(Long id);
}
