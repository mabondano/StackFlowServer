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

/**
 * How a stream is cut into windows.
 *
 * @param size  length of a window, in points or in milliseconds
 * @param slide distance between the starts of two windows; as {@code size} for windows without overlap
 */
public record WindowSpec(Unit unit, long size, long slide) {

    /** What {@code size} and {@code slide} count. */
    public enum Unit {
        COUNT, MILLISECONDS
    }

    public WindowSpec {
        if (size < 1 || slide < 1 || slide > size) {
            throw new IllegalArgumentException("a window needs a size and a slide of 1 to size");
        }
    }
}
