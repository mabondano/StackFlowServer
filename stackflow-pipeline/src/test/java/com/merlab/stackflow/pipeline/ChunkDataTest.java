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

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

/** {@link ChunkData} (G3.2). */
class ChunkDataTest {

    private static final StackElement SIGNAL = StackElement.signal(List.of(1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0))
            .withMeta("unit", "V");

    private static StackElement join(StackElement data, int size, int overlap, UnaryOperator<StackElement> work) {
        List<Chunk> chunks = ChunkPlanner.plan(ChunkData.length(data), new BatchConfig(size, overlap, 1));
        return ChunkData.join(chunks.stream().map(chunk -> work.apply(ChunkData.cut(data, chunk))).toList(), chunks,
                overlap);
    }

    /** The first {@code count} values get lost, as with {@code deriv}. */
    private static UnaryOperator<StackElement> without(int count) {
        return part -> StackElement.signal(((List<?>) part.value()).subList(count, ChunkData.length(part)).stream()
                .map(Double.class::cast).toList());
    }

    private static String refused(int overlap, UnaryOperator<StackElement> work) {
        return assertThrows(ConflictException.class, () -> join(SIGNAL, 3, overlap, work)).getMessage();
    }

    @Test
    void nothingIsLostOrTwice() {
        for (int overlap = 0; overlap < 3; overlap++) {
            assertEquals(SIGNAL, join(SIGNAL, 3, overlap, part -> part));
        }
        StackElement dataset = new StackElement(ElementType.DATASET, null, Map.of(
                "inputs", List.of(List.of(1.0), List.of(2.0), List.of(3.0)),
                "targets", List.of(List.of(0.0), List.of(1.0), List.of(0.0))), Map.of("name", "x"));
        assertEquals(dataset, join(dataset, 2, 1, part -> part));
        StackElement complex = new StackElement(ElementType.COMPLEX_VECTOR, null,
                List.of(List.of(1.0, 0.0), List.of(2.0, 1.0), List.of(3.0, 2.0)), null);
        assertEquals(complex, join(complex, 2, 0, part -> part));
    }

    @Test
    void shorterResultsFitWithEnoughOverlap() {
        assertEquals(without(1).apply(SIGNAL), join(SIGNAL, 3, 1, without(1)));
        assertEquals(without(1).apply(SIGNAL), join(SIGNAL, 3, 2, without(1)));
        assertEquals(without(2).apply(SIGNAL), join(SIGNAL, 3, 2, without(2)));
        assertEquals("every part gives 2 values less than it gets; batch.overlap must be at least 2",
                refused(1, without(2)));
    }

    @Test
    void whatIsTheSameStays() {
        StackElement weights = StackElement.vector(List.of(0.5, 0.5));
        assertEquals(weights, join(SIGNAL, 3, 0, part -> weights));
        assertEquals(StackElement.scalar(2), join(SIGNAL, 3, 2, part -> StackElement.scalar(2)));
        assertEquals("the results of the parts cannot be put together: a part of 3 values gives SCALAR; run the pipeline "
                + "without batch", refused(0, part -> StackElement.scalar((Double) ((List<?>) part.value()).get(0))));
    }
}
