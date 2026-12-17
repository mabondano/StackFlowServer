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

import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/**
 * Saved Merlynix programs, and running one at once (N2.3). Every analyst sees every program, as with the operations of
 * plugins; only who has created one, or an ADMIN, changes it.
 */
public interface MerlynixService {

    /** Ordered by id. */
    List<SavedMerlynix> list(int offset, int limit);

    long count();

    /** @throws com.merlab.stackflow.domain.error.NotFoundException (404) if there is none */
    SavedMerlynix get(long id);

    /**
     * @throws com.merlab.stackflow.domain.error.ValidationFailedException (400) with line and column if the code is wrong
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if the name is taken
     */
    SavedMerlynix create(String username, String name, String description, String code);

    /** Replaces everything. Pipelines that have copied it keep the old code. */
    SavedMerlynix update(String username, boolean admin, long id, String name, String description, String code);

    void delete(String username, boolean admin, long id);

    /**
     * Runs a program and waits for it, at most {@link MerlynixServiceBean#MAX_SECONDS} seconds.
     *
     * @param id     a saved program; {@code null} if {@code code} has the text
     * @param inputs values or references of the data of the user, the last one for the last name of {@code input}
     * @throws com.merlab.stackflow.domain.error.ConflictException (409) if it takes too long, or something is missing
     */
    PipelineOutcome run(String username, boolean admin, Long id, String code, List<StackElement> inputs,
            Map<String, Object> config);
}
