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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * The points of a stream that wait for the calculation. When it is full, the oldest ones go: the newest prices count
 * (DA-019). Several threads may use it.
 */
public final class Buffer {

    private final int capacity;
    private final Deque<StreamPoint> points = new ArrayDeque<>();

    /** @param capacity most points that wait */
    public Buffer(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1");
        }
        this.capacity = capacity;
    }

    /**
     * Adds the points in this order.
     *
     * @return how many of the oldest points were lost
     */
    public synchronized int add(List<StreamPoint> more) {
        points.addAll(more);
        int lost = Math.max(0, points.size() - capacity);
        for (int i = 0; i < lost; i++) {
            points.removeFirst();
        }
        return lost;
    }

    /** Takes the oldest point; {@code null} if nothing waits. */
    public synchronized StreamPoint poll() {
        return points.pollFirst();
    }

    /** How many points find room without losing others. */
    public synchronized int room() {
        return capacity - points.size();
    }

    public synchronized int size() {
        return points.size();
    }
}
