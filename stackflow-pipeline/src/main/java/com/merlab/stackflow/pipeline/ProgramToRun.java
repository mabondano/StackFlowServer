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

import java.util.Set;

/**
 * A version of a pipeline with what its run must know (GSM3.2).
 *
 * @param pipeline the version that runs; without a saved pipeline its version is {@code null}
 * @param owner    user name of the owner of the project
 * @param lent     data of the owner that everybody who sees the project may run with: every {@code LOAD} of the version in
 *                 use (P4). Not of an older one, or the owner could never take the data back.
 */
public record ProgramToRun(SavedPipeline pipeline, String owner, Set<String> lent) {

    public ProgramToRun {
        lent = Set.copyOf(lent);
    }
}
