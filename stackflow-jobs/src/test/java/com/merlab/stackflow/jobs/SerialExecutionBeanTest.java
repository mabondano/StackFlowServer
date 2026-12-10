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
package com.merlab.stackflow.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** {@link SerialExecutionBean} (D3.3) with its real thread. */
class SerialExecutionBeanTest {

    private final SerialExecutionBean serial = new SerialExecutionBean();

    @AfterEach
    void stop() {
        serial.stop();
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void theOrderIsKept() {
        List<Integer> order = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch done = new CountDownLatch(50);
        for (int i = 0; i < 50; i++) {
            int number = i;
            serial.execute(() -> {
                order.add(number);
                done.countDown();
            });
        }
        await(done);
        assertEquals(IntStream.range(0, 50).boxed().toList(), order);
    }

    @Test
    void whatIsWaitingDoesNotStartAfterTheStop() {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch finished = new CountDownLatch(1);
        AtomicBoolean second = new AtomicBoolean();
        serial.execute(() -> {
            started.countDown();
            await(go);
            finished.countDown();
        });
        serial.execute(() -> second.set(true));
        await(started);
        serial.stop();
        go.countDown();
        await(finished); // running work is not interrupted
        assertFalse(second.get());
        assertThrows(RejectedExecutionException.class, () -> serial.execute(() -> { }));
    }
}
