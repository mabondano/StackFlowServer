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
package com.merlab.stackflow.contract.job;

import java.util.List;

/**
 * The job types a client may name in {@code POST /jobs}, schedules and post-process tasks
 * (DISENO_REST_UNIFICADO §5.5 and Annex A.4, with {@code ML_TRAIN} replaced by {@code MODELFORGE_TRAIN} as in
 * DISENO_REVISION_2 §11: training runs remotely on ModelForge, never on this PC).
 *
 * <p>The contract carries them as text; the domain enum {@code JobType} (step D1.1) uses exactly the same names,
 * so no mapping is needed (DA-005). {@code SCRIPT} is not here yet: scripting belongs to Merlynix (group N).</p>
 */
public final class JobTypes {

    // ML (MerLabCore)
    public static final String ML_ALGORITHM = "ML_ALGORITHM";
    public static final String ML_EXAMPLE = "ML_EXAMPLE";
    public static final String ML_PIPELINE = "ML_PIPELINE";
    public static final String ML_SCENARIO = "ML_SCENARIO";
    public static final String ML_USE_CASE = "ML_USE_CASE";
    /** Sends a training order to the remote ModelForge (Mac mini) and follows it. */
    public static final String MODELFORGE_TRAIN = "MODELFORGE_TRAIN";
    public static final String ML_PREDICT = "ML_PREDICT";
    // RAG (PegasusRAG, optional)
    public static final String RAG_QUERY = "RAG_QUERY";
    public static final String RAG_SCENARIO = "RAG_SCENARIO";
    public static final String RAG_INDEXING = "RAG_INDEXING";
    // Data, scenarios and housekeeping
    public static final String DATA_IMPORT = "DATA_IMPORT";
    public static final String SCENARIO_REGRESSION = "SCENARIO_REGRESSION";
    public static final String POST_PROCESS = "POST_PROCESS";
    /** Only for tests: echoes its payload back as the result. */
    public static final String TEST_ECHO = "TEST_ECHO";

    /** All job types, in the order above. */
    public static final List<String> ALL = List.of(
            ML_ALGORITHM, ML_EXAMPLE, ML_PIPELINE, ML_SCENARIO, ML_USE_CASE, MODELFORGE_TRAIN, ML_PREDICT,
            RAG_QUERY, RAG_SCENARIO, RAG_INDEXING,
            DATA_IMPORT, SCENARIO_REGRESSION, POST_PROCESS, TEST_ECHO);

    /** Regular expression that accepts exactly one job type; must match {@link #ALL} (checked by a test). */
    public static final String PATTERN = "ML_ALGORITHM|ML_EXAMPLE|ML_PIPELINE|ML_SCENARIO|ML_USE_CASE|MODELFORGE_TRAIN"
            + "|ML_PREDICT"
            + "|RAG_QUERY|RAG_SCENARIO|RAG_INDEXING"
            + "|DATA_IMPORT|SCENARIO_REGRESSION|POST_PROCESS|TEST_ECHO";

    private JobTypes() {
    }
}
