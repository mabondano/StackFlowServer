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
package com.merlab.stackflow.application.ml;

import com.merlab.stackflow.storage.entity.ModelFiles;
import com.merlab.stackflow.storage.entity.Models;
import java.util.List;

/**
 * Models and their files (H1.2). A user sees the own models, an ADMIN all; for the others a model does not exist
 * ({@link com.merlab.stackflow.domain.error.NotFoundException}). Training and prediction come with H2 and H3.
 */
public interface ModelService {

    /**
     * What a user decides about a model.
     *
     * @param description optional
     * @param origin      {@code MERLABCORE} or {@code MODELFORGE}
     * @param algorithm   for {@code MERLABCORE} the id of an algorithm of {@code GET /ml/algorithms}, in any case
     */
    record Content(String name, String description, String origin, String algorithm) {
    }

    List<Models> list(String username, boolean admin);

    Models get(String username, boolean admin, long id);

    /** @throws com.merlab.stackflow.domain.error.ValidationFailedException if MerLabCore has no such algorithm */
    Models create(String username, Content content);

    /**
     * @throws com.merlab.stackflow.domain.error.ConflictException if the origin is another one
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException like {@link #create}
     */
    Models update(String username, boolean admin, long id, Content content);

    /** The stored files stay. */
    void delete(String username, boolean admin, long id);

    List<ModelFiles> files(String username, boolean admin, long id);

    /**
     * Links a stored file to the model.
     *
     * @param version {@code null} for the last one
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if the caller has no such file, or the model no
     *     such version
     */
    ModelFiles attach(String username, boolean admin, long id, String fileId, String format, Integer version);
}
