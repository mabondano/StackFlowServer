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

import com.merlab.stackflow.pipeline.WindowSpec.Unit;
import java.util.ArrayList;
import java.util.List;

/**
 * Cuts the points of a stream into windows. After every {@link #add}, {@link #next} gives the windows that are complete,
 * until it gives {@code null}. Only one thread may use it.
 *
 * <p>A window of points is complete with its last point. A window of time is complete as soon as a point arrives that lies
 * behind it; the starts are multiples of {@code slide}. The first window starts at the first point. A window without
 * points is left out. A point that is too late for every open window is lost and counted.</p>
 */
public final class WindowAssembler {

    private final WindowSpec spec;
    private final int maxValues;
    private final List<StreamPoint> points = new ArrayList<>();
    private long values;
    private long start;
    private long newest = Long.MIN_VALUE;
    private long late;

    /**
     * @param position  number of the first point, for windows of points
     * @param maxValues most numbers in one window
     */
    public WindowAssembler(WindowSpec spec, long position, int maxValues) {
        this.spec = spec;
        this.start = position;
        this.maxValues = maxValues;
    }

    /**
     * @throws IllegalArgumentException if a window of time gets a point without a time
     * @throws IllegalStateException    if a window would have too many numbers
     */
    public void add(StreamPoint point) {
        int place = points.size();
        if (spec.unit() == Unit.MILLISECONDS) {
            if (point.timestamp() == null) {
                throw new IllegalArgumentException("A window of time needs points with a timestamp");
            }
            long time = point.timestamp();
            if (newest == Long.MIN_VALUE) {
                start = Math.floorDiv(time, spec.slide()) * spec.slide();
            } else if (time < start) {
                late++;
                return;
            }
            while (place > 0 && points.get(place - 1).timestamp() > time) {
                place--;
            }
            newest = Math.max(newest, time);
        }
        if (values + point.values().size() > maxValues) {
            throw new IllegalStateException("A window has more than " + maxValues + " numbers; make it smaller");
        }
        points.add(place, point);
        values += point.values().size();
    }

    /** The next complete window; {@code null} if there is none yet. */
    public StreamWindow next() {
        if (points.isEmpty()) {
            return null;
        }
        boolean time = spec.unit() == Unit.MILLISECONDS;
        if (time && points.get(0).timestamp() >= start + spec.size()) { // nothing happened for a while
            start = (Math.floorDiv(points.get(0).timestamp() - spec.size(), spec.slide()) + 1) * spec.slide();
        }
        long end = start + spec.size();
        if (time ? newest < end : points.size() < spec.size()) {
            return null;
        }
        StreamWindow window = new StreamWindow(start, end, points.subList(0, time ? before(end) : (int) spec.size()));
        start += spec.slide();
        List<StreamPoint> over = points.subList(0, time ? before(start) : (int) spec.slide());
        over.forEach(point -> values -= point.values().size());
        over.clear();
        return window;
    }

    private int before(long time) {
        int count = 0;
        while (count < points.size() && points.get(count).timestamp() < time) {
            count++;
        }
        return count;
    }

    /** Points that were too late since the last call. */
    public long takeLate() {
        long count = late;
        late = 0;
        return count;
    }
}
