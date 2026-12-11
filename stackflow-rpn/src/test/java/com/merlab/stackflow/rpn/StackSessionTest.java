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
package com.merlab.stackflow.rpn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import org.junit.jupiter.api.Test;

class StackSessionTest {

    private static final StackElement ONE = StackElement.scalar(1);
    private static final StackElement TWO = StackElement.scalar(2);
    private static final StackElement SIGNAL = StackElement.signal(List.of(1.0, 2.0, 3.0));

    private final StackSession session = new StackSession("s-1", 3, 5);

    @Test
    void theLastOneIsOnTop() {
        session.push(List.of(ONE, TWO));
        assertEquals(TWO, session.peek());
        assertEquals(TWO, session.pop());
        assertEquals(ONE, session.pop());
        assertNull(session.peek());
        assertEquals("The stack is empty", assertThrows(ConflictException.class, session::pop).getMessage());
    }

    @Test
    void aSnapshotStaysAsItWas() {
        session.push(List.of(ONE));
        List<StackElement> before = session.snapshot();
        session.push(List.of(TWO));
        assertEquals(List.of(ONE), before);
        assertEquals(List.of(ONE, TWO), session.snapshot());
        assertEquals(2, session.depth());
    }

    @Test
    void aFullStackTakesAllOrNothing() {
        session.push(List.of(ONE, ONE));
        assertThrows(ConflictException.class, () -> session.push(List.of(TWO, TWO)), "four elements, three allowed");
        assertEquals(List.of(ONE, ONE), session.snapshot());
    }

    @Test
    void theValuesAreLimitedToo() {
        session.push(List.of(SIGNAL));
        assertThrows(ConflictException.class, () -> session.push(List.of(SIGNAL)), "six values, five allowed");
        session.replace(List.of(ONE));
        assertEquals(List.of(ONE), session.snapshot());
    }
}
