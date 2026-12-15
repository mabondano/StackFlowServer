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

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Cuts the values of a stack element into parts and puts the results together again (G3.2). Plain Java. */
final class ChunkData {

    private ChunkData() {
    }

    /** Values of a signal or vector, rows of a dataset; -1 for what has no parts. */
    static int length(StackElement element) {
        if (element.value() instanceof List<?> values) {
            return values.size();
        }
        return element.value() instanceof Map<?, ?> dataset
                ? ((List<?>) dataset.values().iterator().next()).size() : -1;
    }

    static StackElement cut(StackElement element, Chunk chunk) {
        return between(element, chunk.from(), chunk.end());
    }

    private static StackElement between(StackElement element, int from, int to) {
        if (from == 0 && to == length(element)) {
            return element;
        }
        Object value;
        if (element.value() instanceof Map<?, ?> dataset) {
            Map<Object, Object> rows = new LinkedHashMap<>();
            dataset.forEach((name, table) -> rows.put(name, ((List<?>) table).subList(from, to)));
            value = rows;
        } else {
            value = ((List<?>) element.value()).subList(from, to);
        }
        return new StackElement(element.type(), null, value, element.meta());
    }

    /**
     * Puts the results of one place of the stack together.
     *
     * <p>An operation may give a few values less than it gets, such as {@code deriv} or {@code gsmooth}. Up to the overlap
     * that is no problem: every value of the whole result is there, and only once. What is the same in all parts, such as
     * the weights of a filter, is not put together.</p>
     *
     * @param results one for each part, in order
     * @throws ConflictException if they do not belong together
     */
    static StackElement join(List<StackElement> results, List<Chunk> chunks, int overlap) {
        StackElement first = results.get(0);
        if (results.size() == 1) {
            return first;
        }
        int lost = chunks.get(0).size() - length(first);
        boolean parts = length(first) >= 0 && lost >= 0;
        boolean same = true;
        for (int i = 1; i < results.size(); i++) {
            StackElement one = results.get(i);
            parts &= one.type() == first.type() && length(one) == chunks.get(i).size() - lost;
            same &= one.value().equals(first.value());
        }
        if (parts && lost <= overlap) {
            return together(results, chunks, lost);
        }
        if (same) {
            return first;
        }
        throw new ConflictException(parts
                ? "every part gives " + lost + " values less than it gets; batch.overlap must be at least " + lost
                : "the results of the parts cannot be put together: a part of " + chunks.get(0).size() + " values gives "
                        + describe(first) + "; run the pipeline without batch");
    }

    private static String describe(StackElement element) {
        return element.type() + (length(element) < 0 ? "" : " of " + length(element));
    }

    private static StackElement together(List<StackElement> results, List<Chunk> chunks, int lost) {
        StackElement first = results.get(0);
        Map<Object, List<Object>> tables = new LinkedHashMap<>();
        for (int i = 0; i < results.size(); i++) {
            int twice = i == 0 ? 0 : chunks.get(i).overlap() - lost;
            StackElement own = between(results.get(i), twice, length(results.get(i)));
            Map<?, ?> values = own.type() == ElementType.DATASET ? (Map<?, ?>) own.value() : Map.of("", own.value());
            values.forEach((name, table) -> tables.computeIfAbsent(name, any -> new ArrayList<>())
                    .addAll((List<?>) table));
        }
        return new StackElement(first.type(), null, first.type() == ElementType.DATASET ? tables : tables.get(""),
                first.meta());
    }
}
