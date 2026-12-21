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
package com.merlab.stackflow.pipeline;

import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import java.util.List;

/**
 * The pipeline of a project (GSM2.3, {@code /projects/{id}/pipeline}). Who sees the project sees its pipeline; only the
 * owner and an ADMIN change it.
 *
 * <p>In every method {@code username} is the logged-in user and {@code admin} tells whether the user has the role ADMIN.
 * All throw {@link com.merlab.stackflow.domain.error.NotFoundException} (404) if there is no such project for the user.</p>
 */
public interface PipelineService {

    /** The version in use; without any version, an empty program. */
    SavedPipeline get(String username, boolean admin, long projectId);

    /**
     * Saves the program as a new version and puts it in use.
     *
     * @throws com.merlab.stackflow.domain.error.ForbiddenException (403) for a member who is not the owner
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if a step is wrong, or loads data that
     *         does not belong to the owner of the project
     */
    SavedPipeline save(String username, boolean admin, long projectId, PipelineDefinition program);

    /** One page of the versions, the newest first. */
    List<SavedPipeline> versions(String username, boolean admin, long projectId, int offset, int limit);

    long countVersions(String username, boolean admin, long projectId);

    /**
     * Puts an older or a newer version in use; no version is lost.
     *
     * @throws com.merlab.stackflow.domain.error.ForbiddenException (403) for a member who is not the owner
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if there is no such version
     */
    SavedPipeline use(String username, boolean admin, long projectId, int version);

    /**
     * A version with what its run must know (GSM3.2); who sees the project may run it.
     *
     * @param version {@code null} for the one in use
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if there is no such version
     */
    ProgramToRun toRun(String username, boolean admin, long projectId, Integer version);

    /**
     * As {@link #toRun}, for a caller that has checked who asks, such as a scenario of the project (GSM5.2).
     *
     * @return {@code null} if there is no such version
     */
    ProgramToRun find(long projectId, Integer version);

    /**
     * Steps that are not saved, checked as for {@link #save}, to run them in this project.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if a step is wrong; one detail for each
     */
    ProgramToRun toTry(String username, boolean admin, long projectId, PipelineDefinition given);
}
