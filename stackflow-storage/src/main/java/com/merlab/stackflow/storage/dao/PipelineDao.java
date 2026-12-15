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

import com.merlab.stackflow.storage.entity.PipelineVersions;
import com.merlab.stackflow.storage.entity.Pipelines;
import java.util.List;

/** Data access of the pipelines, their versions and their steps (GSM2.2). */
public interface PipelineDao {

    /** The pipeline of a project, or {@code null} if none was saved yet. */
    Pipelines findByProject(long projectId);

    /**
     * Whoever else wants to change the pipeline of this project waits until the transaction ends, so two versions never
     * get the same number. It must be the first thing that the transaction does in the database: MariaDB shows everything
     * as it was at the first read, and refuses to change a row that somebody has changed since then.
     */
    void lock(long projectId);

    /** The highest number of its versions, 0 without any. */
    int lastVersion(long pipelineId);

    /** One version with its steps, or {@code null}. */
    PipelineVersions findVersion(long pipelineId, int number);

    /** One page of the versions with their steps, the newest first. */
    List<PipelineVersions> findVersions(long pipelineId, int offset, int limit);

    long countVersions(long pipelineId);

    /** Stores a new pipeline. */
    void save(Pipelines pipeline);

    /** Stores a new version with its steps; afterwards it has its id and {@code createdAt}. */
    void save(PipelineVersions version);

    /** Stores which version is in use. */
    void update(Pipelines pipeline);
}
