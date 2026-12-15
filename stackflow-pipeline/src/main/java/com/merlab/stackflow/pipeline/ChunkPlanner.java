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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.util.ArrayList;
import java.util.List;

/** Where long data is cut (G3.1). Plain Java. */
final class ChunkPlanner {

    /** Every part costs time of its own; more of them are a mistake in the request. */
    static final int MAX_CHUNKS = 10_000;

    private ChunkPlanner() {
    }

    /**
     * @param length number of values, at least 1
     * @return the parts in order; the last one may be shorter
     * @throws ValidationFailedException if there would be too many
     */
    static List<Chunk> plan(int length, BatchConfig config) {
        int size = config.chunkSize();
        long count = ((long) length + size - 1) / size;
        if (count > MAX_CHUNKS) {
            String message = length + " values need a chunkSize of at least " + ((length - 1) / MAX_CHUNKS + 1);
            throw new ValidationFailedException(message, List.of(new ErrorDetail("batch.chunkSize", message)));
        }
        List<Chunk> chunks = new ArrayList<>((int) count);
        for (int i = 0; i < count; i++) {
            int start = i * size;
            chunks.add(new Chunk(i, Math.max(0, start - config.overlap()), start,
                    (int) Math.min(length, (long) start + size)));
        }
        return chunks;
    }
}
