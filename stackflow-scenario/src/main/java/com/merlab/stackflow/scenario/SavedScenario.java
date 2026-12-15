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

import com.merlab.stackflow.domain.stack.StackElement;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * A scenario as it is stored, and whether it can run (GSM5.2, DISENO_GSM §4).
 *
 * @param pipelineVersion {@code null} without a project, or if its pipeline had no version yet: then the one in use runs
 * @param missing         what is missing, such as {@code projectId}, {@code config.cutoff} or {@code signal:12}
 * @param goldenRunId     the reference run; {@code null} without one
 * @param createdBy       {@code null} if that user was deleted
 */
public record SavedScenario(long id, String name, String description, Long projectId, Integer pipelineVersion,
        List<Data> data, Map<String, Object> config, List<StackElement> stackSnapshot, List<String> missing,
        Long goldenRunId, Long createdBy, Instant createdAt, Instant updatedAt) {

    /** It can be started; that does not promise that the calculation works. */
    public boolean ready() {
        return missing.isEmpty();
    }

    /**
     * @param id        id inside the scenario
     * @param available {@code false} if the data was deleted or is not lent any more
     */
    public record Data(long id, String ref, String role, boolean available) {
    }
}
