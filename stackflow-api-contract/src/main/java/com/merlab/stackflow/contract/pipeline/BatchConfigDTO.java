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
 * How to split a pipeline run into chunks ({@code BatchConfig} of DISENO_REVISION_2 §7,
 * DA-017). Optional part of the body of
 * {@code POST /projects/{id}/pipeline/runs} (step G3.3); without it the pipeline runs on the
 * whole data in one piece.
 *
 * <p>The loaded data is cut into chunks of {@code chunkSize} samples (signals) or rows (datasets), and up to
 * {@code parallelism} chunks run at the same time. All fields are optional and have defaults. The results are put
 * together in order.</p>
 *
 * <p>A filter needs values from before the cut, and {@code overlap} gives them to each chunk once more: {@code window - 1}
 * for {@code window movavg}, 1 for {@code deriv}, 6 times sigma for {@code gsmooth}. {@code lpf}, {@code hpf} and
 * {@code bpf} remember all values before, less and less: the larger the overlap, the smaller the difference.</p>
 *
 * <p>What needs the whole signal cannot run in chunks, such as {@code norm}, {@code fft} or an algorithm: the request is
 * refused. If one chunk fails, the run fails and nothing is stored. {@code SAVE} is only possible at the end and stores the
 * whole result once; if that has more than a million values, the output of the run is its reference.</p>
 *
 * <p>Example: {@code {"chunkSize":65536,"overlap":19,"parallelism":4}}</p>
 *
 * @param chunkSize   samples or rows per chunk, 1 to {@value #MAX_CHUNK_SIZE}; {@value #DEFAULT_CHUNK_SIZE}
 *                    when missing
 * @param overlap     values before a chunk that it gets once more, less than {@code chunkSize};
 *                    {@value #DEFAULT_OVERLAP} when missing
 * @param parallelism chunks run at the same time, 1 to {@value #MAX_PARALLELISM}; {@value #DEFAULT_PARALLELISM}
 *                    when missing
 */
public record BatchConfigDTO(
        @Min(1) @Max(MAX_CHUNK_SIZE) Integer chunkSize,
        @Min(0) @Max(MAX_CHUNK_SIZE) Integer overlap,
        @Min(1) @Max(MAX_PARALLELISM) Integer parallelism) {

    /** Chunk size when not given. */
    public static final int DEFAULT_CHUNK_SIZE = 10_000;

    /** Largest chunk. */
    public static final int MAX_CHUNK_SIZE = 10_000_000;

    /** Overlap when not given. */
    public static final int DEFAULT_OVERLAP = 0;

    /** Parallel chunks when not given: one at a time. */
    public static final int DEFAULT_PARALLELISM = 1;

    /** Most chunks at the same time; the server may use fewer if it has fewer worker threads. */
    public static final int MAX_PARALLELISM = 16;

    /** {@code chunkSize}, or {@link #DEFAULT_CHUNK_SIZE} when not given. */
    public int chunkSizeOrDefault() {
        return chunkSize == null ? DEFAULT_CHUNK_SIZE : chunkSize;
    }

    /** {@code overlap}, or {@link #DEFAULT_OVERLAP} when not given. */
    public int overlapOrDefault() {
        return overlap == null ? DEFAULT_OVERLAP : overlap;
    }

    /** {@code parallelism}, or {@link #DEFAULT_PARALLELISM} when not given. */
    public int parallelismOrDefault() {
        return parallelism == null ? DEFAULT_PARALLELISM : parallelism;
    }
}
