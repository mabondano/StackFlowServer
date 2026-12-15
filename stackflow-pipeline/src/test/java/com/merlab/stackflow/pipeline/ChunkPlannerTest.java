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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link ChunkPlanner} (G3.1). */
class ChunkPlannerTest {

    private static List<Chunk> plan(int length, int size, int overlap) {
        return ChunkPlanner.plan(length, new BatchConfig(size, overlap, 1));
    }

    @Test
    void everyValueBelongsToOnePart() {
        assertEquals(List.of(new Chunk(0, 0, 0, 4), new Chunk(1, 4, 4, 8), new Chunk(2, 8, 8, 10)), plan(10, 4, 0));
        assertEquals(List.of(new Chunk(0, 0, 0, 4), new Chunk(1, 1, 4, 8), new Chunk(2, 5, 8, 9)), plan(9, 4, 3));
        assertEquals(List.of(new Chunk(0, 0, 0, 4)), plan(4, 4, 3));
        assertEquals(4, plan(9, 4, 3).get(2).size());
        assertEquals(3, plan(9, 4, 3).get(2).overlap());
        List<Chunk> large = plan(Integer.MAX_VALUE, 10_000_000, 1);
        assertEquals(215, large.size());
        assertEquals(Integer.MAX_VALUE, large.get(214).end());
    }

    @Test
    void tooManyPartsAreRefused() {
        assertEquals(10_000, plan(1_000_000, 100, 0).size());
        ValidationFailedException e = assertThrows(ValidationFailedException.class, () -> plan(1_000_001, 100, 0));
        assertEquals("batch.chunkSize", e.details().get(0).field());
        assertEquals("1000001 values need a chunkSize of at least 101", e.getMessage());
    }

    @Test
    void anOverlapIsShorterThanAPart() {
        assertThrows(IllegalArgumentException.class, () -> new BatchConfig(4, 4, 1));
        assertThrows(IllegalArgumentException.class, () -> new BatchConfig(0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new BatchConfig(4, 0, 17));
    }
}
