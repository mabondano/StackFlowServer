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
package com.merlab.stackflow.adapter.jakarta.common;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.Executor;

/** Works off what one client sends, one after the other and in order, without blocking a network thread (I2.2). */
public final class SerialQueue {

    private final Executor executor;
    private final int most;
    private final Deque<Runnable> waiting = new ArrayDeque<>();
    private boolean busy;

    /** @param most most tasks that wait */
    public SerialQueue(Executor executor, int most) {
        this.executor = executor;
        this.most = most;
    }

    /** @return {@code false} if too many wait; then the task is not done */
    public synchronized boolean add(Runnable task) {
        if (waiting.size() >= most) {
            return false;
        }
        waiting.add(task);
        if (!busy) {
            busy = true;
            executor.execute(this::work);
        }
        return true;
    }

    private void work() {
        for (Runnable task = next(); task != null; task = next()) {
            task.run();
        }
    }

    private synchronized Runnable next() {
        Runnable task = waiting.poll();
        busy = task != null;
        return task;
    }
}
