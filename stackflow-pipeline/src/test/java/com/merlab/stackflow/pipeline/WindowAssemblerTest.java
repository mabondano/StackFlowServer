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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.pipeline.WindowSpec.Unit;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link Buffer}, {@link WindowAssembler} and {@link StreamWindow} (I1.2). */
class WindowAssemblerTest {

    private static StreamPoint at(long time) {
        return new StreamPoint(time, List.of((double) time));
    }

    /** Every window as {@code start-end:values}. */
    private static List<String> windows(WindowAssembler assembler, long... times) {
        List<String> all = new ArrayList<>();
        for (long time : times) {
            assembler.add(at(time));
            for (StreamWindow window = assembler.next(); window != null; window = assembler.next()) {
                all.add(window.start() + "-" + window.end() + ":"
                        + window.points().stream().map(StreamPoint::timestamp).toList());
            }
        }
        return all;
    }

    private static WindowAssembler count(long size, long slide, long position) {
        return new WindowAssembler(new WindowSpec(Unit.COUNT, size, slide), position, 100);
    }

    private static WindowAssembler time(long size, long slide) {
        return new WindowAssembler(new WindowSpec(Unit.MILLISECONDS, size, slide), 0, 100);
    }

    @Test
    void windowsOfPoints() {
        assertEquals(List.of("0-3:[1, 2, 3]", "3-6:[4, 5, 6]"), windows(count(3, 3, 0), 1, 2, 3, 4, 5, 6, 7));
        assertEquals(List.of("10-13:[1, 2, 3]", "12-15:[3, 4, 5]"), windows(count(3, 2, 10), 1, 2, 3, 4, 5, 6));
        assertEquals(List.of("0-3:[5, 1, 9]"), windows(count(3, 3, 0), 5, 1, 9), "the time does not matter");
    }

    @Test
    void windowsOfTimeEndWithTheNextPoint() {
        assertEquals(List.of("100-200:[110, 150]", "200-300:[200, 299]"),
                windows(time(100, 100), 110, 150, 200, 299, 300));
        assertEquals(List.of("100-200:[110, 150]", "150-250:[150, 240]"), windows(time(100, 50), 110, 150, 240, 260));
    }

    @Test
    void aPauseHasNoWindows() {
        assertEquals(List.of("100-200:[110]", "900-1000:[999]", "950-1050:[999, 1000]"),
                windows(time(100, 50), 110, 999, 1000, 1060));
        assertEquals(List.of("1-101:[1]"), windows(time(100, 1), 1, 9_000_000_000_000L));
    }

    @Test
    void aLatePointIsPutInOrderOrCounted() {
        WindowAssembler assembler = time(100, 100);
        assertEquals(List.of("100-200:[110, 120, 190]"), windows(assembler, 110, 190, 120, 205, 150, 160));
        assertEquals(2, assembler.takeLate());
        assertEquals(0, assembler.takeLate());
        assertThrows(IllegalArgumentException.class, () -> assembler.add(new StreamPoint(null, List.of(1.0))));
    }

    @Test
    void aWindowHasALimit() {
        WindowAssembler assembler = new WindowAssembler(new WindowSpec(Unit.COUNT, 5, 5), 0, 4);
        assembler.add(new StreamPoint(null, List.of(1.0, 2.0)));
        assembler.add(new StreamPoint(null, List.of(1.0, 2.0)));
        assertThrows(IllegalStateException.class, () -> assembler.add(new StreamPoint(null, List.of(1.0))));
        assertThrows(IllegalArgumentException.class, () -> new WindowSpec(Unit.COUNT, 5, 6));
    }

    @Test
    void everyChannelIsASignal() {
        StreamPoint one = new StreamPoint(null, List.of(1.0, 10.0));
        StreamPoint two = new StreamPoint(null, List.of(2.0, 20.0));
        assertEquals(List.of(StackElement.signal(List.of(1.0, 2.0)), StackElement.signal(List.of(10.0, 20.0))),
                new StreamWindow(0, 2, List.of(one, two)).toStack());
        assertThrows(IllegalArgumentException.class, () -> new StreamWindow(0, 2, List.of(one, at(3))).toStack());
    }

    @Test
    void aFullBufferLosesTheOldest() {
        Buffer buffer = new Buffer(3);
        assertEquals(0, buffer.add(List.of(at(1), at(2))));
        assertEquals(1, buffer.add(List.of(at(3), at(4))));
        assertEquals(3, buffer.size());
        assertEquals(at(2), buffer.poll());
        assertEquals(1, buffer.add(List.of(at(5), at(6))));
        assertEquals(List.of(at(4), at(5), at(6)), List.of(buffer.poll(), buffer.poll(), buffer.poll()));
        assertNull(buffer.poll());
    }
}
