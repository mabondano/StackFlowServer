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
package com.merlab.stackflow.contract.pipeline;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * How to split a pipeline run into chunks ({@code BatchConfig} of DISENO_REVISION_2 §7, used by
 * {@code runBatch}). Optional part of the body of
 * {@code POST /projects/{id}/pipeline/runs} (step G3.3); without it the pipeline runs on the
 * whole data in one piece.
 *
 * <p>The loaded data is cut into chunks of {@code chunkSize} samples (signals) or rows (datasets), and up to
 * {@code parallelism} chunks run at the same time. Both fields are optional and have defaults.</p>
 *
 * <p>Example: {@code {"chunkSize":65536,"parallelism":4}}</p>
 *
 * @param chunkSize   samples or rows per chunk, 1 to {@value #MAX_CHUNK_SIZE}; {@value #DEFAULT_CHUNK_SIZE}
 *                    when missing
 * @param parallelism chunks run at the same time, 1 to {@value #MAX_PARALLELISM}; {@value #DEFAULT_PARALLELISM}
 *                    when missing
 */
public record BatchConfigDTO(
        @Min(1) @Max(MAX_CHUNK_SIZE) Integer chunkSize,
        @Min(1) @Max(MAX_PARALLELISM) Integer parallelism) {

    /** Chunk size when not given. */
    public static final int DEFAULT_CHUNK_SIZE = 10_000;

    /** Largest chunk. */
    public static final int MAX_CHUNK_SIZE = 10_000_000;

    /** Parallel chunks when not given: one at a time. */
    public static final int DEFAULT_PARALLELISM = 1;

    /** Most chunks at the same time; the server may use fewer if it has fewer worker threads. */
    public static final int MAX_PARALLELISM = 16;

    /** {@code chunkSize}, or {@link #DEFAULT_CHUNK_SIZE} when not given. */
    public int chunkSizeOrDefault() {
        return chunkSize == null ? DEFAULT_CHUNK_SIZE : chunkSize;
    }

    /** {@code parallelism}, or {@link #DEFAULT_PARALLELISM} when not given. */
    public int parallelismOrDefault() {
        return parallelism == null ? DEFAULT_PARALLELISM : parallelism;
    }
}
