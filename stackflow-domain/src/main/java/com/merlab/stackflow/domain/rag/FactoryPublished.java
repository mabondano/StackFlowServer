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
package com.merlab.stackflow.domain.rag;

import java.util.List;
import java.util.Map;

/** What was published with the UseCase Factory, and how it is taken back (J8). */
public final class FactoryPublished {

    private FactoryPublished() {
    }

    /**
     * A published use case.
     *
     * @param status in the words of the engine: {@code Available}, {@code Unavailable} or {@code Cleanup Pending}
     * @param mode   {@code Compose} or {@code Fixed Template}
     */
    public record Entry(String id, String title, String family, String status, String mode, String target) {
    }

    /**
     * What a deletion would do.
     *
     * @param revision says that nobody has changed the use case since
     */
    public record Deletion(String id, String title, String revision, List<String> removes, List<String> keeps) {
    }

    /**
     * What a cleanup did.
     *
     * @param steps      each step and what became of it
     * @param failedStep the step to repeat; {@code null} if all is done
     */
    public record Cleanup(String status, Map<String, String> steps, String failedStep) {
    }

    /**
     * The script of a research report (J10.2).
     *
     * @param revision         of the script in use; empty if there is none
     * @param previousRevision the one a restore brings back; empty if there is none
     * @param grants           {@code null} if it may not call the engine
     */
    public record ScriptState(String useCaseId, String title, String revision, String language, String name,
            String previousRevision, String previousLanguage, String grants) {
    }
}
