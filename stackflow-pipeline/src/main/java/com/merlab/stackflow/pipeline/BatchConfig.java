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

/**
 * How to calculate long data in parts (G3.1), the same as {@code BatchConfigDTO}.
 *
 * @param chunkSize   new values of a part
 * @param overlap     values before them that a part gets once more, so that a filter has something to start with; less than
 *                    {@code chunkSize}. They are not in the result twice.
 * @param parallelism parts at the same time
 */
public record BatchConfig(int chunkSize, int overlap, int parallelism) {

    public static final int DEFAULT_CHUNK_SIZE = 10_000;
    public static final int MAX_CHUNK_SIZE = 10_000_000;
    public static final int DEFAULT_OVERLAP = 0;
    public static final int DEFAULT_PARALLELISM = 1;
    public static final int MAX_PARALLELISM = 16;

    public BatchConfig {
        if (chunkSize < 1 || chunkSize > MAX_CHUNK_SIZE || overlap < 0 || overlap >= chunkSize || parallelism < 1
                || parallelism > MAX_PARALLELISM) {
            throw new IllegalArgumentException("chunkSize " + chunkSize + ", overlap " + overlap + ", parallelism "
                    + parallelism);
        }
    }
}
