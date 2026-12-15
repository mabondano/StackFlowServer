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

import com.merlab.stackflow.domain.stack.StackElement;
import java.util.ArrayList;
import java.util.List;

/**
 * The points of one window, in order.
 *
 * @param start position of the first point, or epoch milliseconds
 * @param end   exclusive, in the same unit
 */
public record StreamWindow(long start, long end, List<StreamPoint> points) {

    public StreamWindow {
        points = List.copyOf(points);
    }

    /**
     * One signal for each channel, in the order of the values; the last one lies on top (DA-019).
     *
     * @throws IllegalArgumentException if the points do not all have the same number of values
     */
    public List<StackElement> toStack() {
        int channels = points.get(0).values().size();
        List<StackElement> stack = new ArrayList<>(channels);
        for (int channel = 0; channel < channels; channel++) {
            List<Double> samples = new ArrayList<>(points.size());
            for (StreamPoint point : points) {
                if (point.values().size() != channels) {
                    throw new IllegalArgumentException("The points of a window need the same number of values, not "
                            + channels + " and " + point.values().size());
                }
                samples.add(point.values().get(channel));
            }
            stack.add(StackElement.signal(samples));
        }
        return stack;
    }
}
