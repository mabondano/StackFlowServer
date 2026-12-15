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
package com.merlab.stackflow.adapter.jakarta.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.stream.StreamResultDTO;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

/** {@link StreamResultFeed} and {@link SerialQueue} (I2.2). */
class StreamResultFeedTest {

    private final Queue<Runnable> tasks = new ArrayDeque<>();
    private final List<Long> sent = new ArrayList<>();
    private Runnable taken;
    private long stored;

    private final StreamResultFeed feed = new StreamResultFeed(1, after -> LongStream.range(after + 1, stored).limit(2)
            .mapToObj(StreamResultFeedTest::result).toList(), new StreamResultFeed.Channel() {

                @Override
                public void send(StreamResultDTO result, Runnable done) {
                    sent.add(result.windowIndex());
                    taken = done;
                }

                @Override
                public void fail(RuntimeException error) {
                    throw error;
                }
            }, tasks::add);

    private static StreamResultDTO result(long index) {
        return new StreamResultDTO(3L, index, index, index + 1, 1, null, null, null, "2026-12-16T12:00:00Z");
    }

    private void work() {
        while (!tasks.isEmpty()) {
            tasks.remove().run();
        }
    }

    private void clientTakes() {
        Runnable done = taken;
        taken = null;
        done.run();
        work();
    }

    @Test
    void everyWindowOnceAndInOrderForASlowClient() {
        stored = 5;
        feed.signal();
        work();
        assertEquals(List.of(2L), sent, "the next one waits for the client");
        stored = 7;
        feed.signal();
        feed.signal();
        assertTrue(tasks.isEmpty(), "somebody is busy already");
        while (taken != null) {
            clientTakes();
        }
        assertEquals(List.of(2L, 3L, 4L, 5L, 6L), sent);
        stored = 8;
        feed.signal();
        work();
        assertEquals(6, sent.size(), "it goes on after a pause");
    }

    @Test
    void aQueueKeepsTheOrderAndHasALimit() {
        List<Integer> done = new ArrayList<>();
        SerialQueue queue = new SerialQueue(tasks::add, 2);
        assertTrue(queue.add(() -> done.add(1)));
        assertTrue(queue.add(() -> done.add(2)));
        assertFalse(queue.add(() -> done.add(3)));
        assertEquals(1, tasks.size());
        work();
        assertTrue(queue.add(() -> done.add(4)));
        work();
        assertEquals(List.of(1, 2, 4), done);
    }
}
