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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/**
 * Runs the program of a project with the data of a user (GSM3.2, DISENO_GSM §6), for the Run button and for the scenarios.
 *
 * <p>A user runs with their own data and with what is lent in the project ({@link LentData}); an ADMIN with all data.
 * What the program stores belongs to the one who runs it.</p>
 */
public interface PipelineExecutor {

    /**
     * Checks what can be known without the user.
     *
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) if the configuration is wrong
     */
    void validate(PipelineRunRequest request);

    /**
     * Checks whether it could run now, without loading any data.
     *
     * @param admin whether the user has the role ADMIN
     * @return the same request with the version that would run
     * @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is no such project for the user
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) for a wrong configuration or version, or a
     *         program that cannot run in parts
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if something is missing; one detail for each
     */
    PipelineRunRequest check(String username, boolean admin, PipelineRunRequest request);

    /**
     * What is still missing, for a caller that has checked who asks (GSM5.2).
     *
     * @param username who would run it; {@code null} if that user was deleted
     * @return one detail for each, such as {@code steps}, {@code data}, {@code config.cutoff} or {@code signal:12}
     */
    List<ErrorDetail> missing(String username, boolean admin, ProgramToRun toRun, PipelineRunRequest request);

    /**
     * Checks everything again and calculates, without a transaction around it.
     *
     * @param username who runs it; the roles are read from the database, because they may have changed since the order
     * @throws com.merlab.stackflow.domain.error.ForbiddenException if the user may not run anything (any more)
     * @throws StepFailedException if a step cannot be done
     */
    PipelineRun run(String username, PipelineRunRequest request, StepListener listener);

    /**
     * As {@link #run}, for steps that belong to no project (GSM11.2), with the data of the user.
     *
     * @param stack what lies on the stack at the beginning, bottom first
     * @throws com.merlab.stackflow.domain.error.ConflictException if something is missing; one detail for each
     */
    PipelineOutcome runSteps(String username, PipelineDefinition steps, List<StackElement> stack,
            Map<String, Object> config, StepListener listener);

    /**
     * Tries steps of a project that are not saved, and gives the stack after each one. Nothing is stored: a step that saves
     * leaves the stack as it is.
     *
     * @param request what the steps need; its version and its parts do not count
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException if a step is wrong; one detail for each
     * @throws com.merlab.stackflow.domain.error.ConflictException if something is missing, or it takes too long or gives
     *         too much
     */
    PipelineTrace trace(String username, boolean admin, PipelineDefinition steps, PipelineRunRequest request);
}
