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
 * One part of long data (G3.1).
 *
 * @param index from 0
 * @param from  first value that it gets
 * @param start first value that is its own; the ones before belong to the part before
 * @param end   after its last value
 */
record Chunk(int index, int from, int start, int end) {

    /** How many values it gets. */
    int size() {
        return end - from;
    }

    /** How many of them belong to the part before. */
    int overlap() {
        return start - from;
    }
}
