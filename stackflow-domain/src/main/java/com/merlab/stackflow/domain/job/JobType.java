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
package com.merlab.stackflow.domain.job;

/**
 * Kind of work of a job (D1.1). The names are those of {@code contract.job.JobTypes}, so no mapping is needed (DA-005;
 * checked by {@code JobNamesTest}).
 */
public enum JobType {

    /** One algorithm of MerLabCore. */
    ML_ALGORITHM,
    /** One of the examples that come with MerLabCore. */
    ML_EXAMPLE,
    /** A stored pipeline. */
    ML_PIPELINE,
    /** A stored scenario. */
    ML_SCENARIO,
    /** A stored use case. */
    ML_USE_CASE,
    /** Sends a training order to the remote ModelForge and follows it; nothing is trained here. */
    MODELFORGE_TRAIN,
    /** Prediction with a trained model. */
    ML_PREDICT,
    /** A question to PegasusRAG (optional engine). */
    RAG_QUERY,
    /** A scenario of PegasusRAG. */
    RAG_SCENARIO,
    /** Indexing documents for PegasusRAG. */
    RAG_INDEXING,
    /** Import of a file or of an external source. */
    DATA_IMPORT,
    /** Runs scenarios again and compares them with their expected results. */
    SCENARIO_REGRESSION,
    /** Work that follows another job. */
    POST_PROCESS,
    /** Only for tests: the result is the payload. */
    TEST_ECHO
}
