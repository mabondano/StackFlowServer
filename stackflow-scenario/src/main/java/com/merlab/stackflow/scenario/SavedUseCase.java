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
package com.merlab.stackflow.scenario;

import java.time.Instant;
import java.util.List;

/**
 * A use case as the user sees it (GSM8.2).
 *
 * @param available for each reference of the content, {@code false} if the object was deleted or the user may no longer
 *                  see it
 * @param missing   what is missing before it can run, such as {@code steps}, {@code config.k}, {@code steps[0].id} or
 *                  {@code steps[1].scenario.projectId}
 */
public record SavedUseCase(long id, UseCaseContent content, List<Boolean> available, List<String> missing, long createdBy,
        Instant createdAt, Instant updatedAt) {

    /** It can be started; that does not promise that the calculation works. */
    public boolean ready() {
        return missing.isEmpty();
    }
}
