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
package com.merlab.stackflow.jobs;

/** How the jobs of a {@link JobHandler} run (D3.3, DISENO_CLASES_REST §3.5). */
public enum ExecutionLane {

    /** Any number at the same time. */
    PARALLEL,
    /**
     * Only one at a time in the whole server, in the order in which they came. For work that is not safe in parallel, for
     * example the examples of MerLabCore, which take over {@code System.out}.
     */
    SERIAL
}
