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
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link DataFingerprint} (GSM3.2). */
class DataFingerprintTest {

    private static final StackElement VOICE = StackElement.signal(List.of(0.5, 0.6)).withMeta("sampleRate", 8000);

    private static StackElement dataset(Object inputs, Object targets) {
        return new StackElement(ElementType.DATASET, null, Map.of("inputs", inputs, "targets", targets), null);
    }

    @Test
    void theNameDoesNotCount() {
        String voice = DataFingerprint.of(VOICE);
        assertEquals(64, voice.length());
        assertEquals(voice, DataFingerprint.of(VOICE.withMeta("name", "other")));
        assertEquals(voice, DataFingerprint.of(StackElement.signal(List.of(0.5, 0.6)).withMeta("sampleRate", 8000.0)));
    }

    /** Old runs keep theirs, so it must never change. */
    @Test
    void itStaysTheSameForever() {
        assertEquals("52328d2a37c5687e6072ec6d7f1ce72ae691c2926518492099a8bb2e9947b320",
                DataFingerprint.of(StackElement.signal(List.of(1.0, 2.0))));
    }

    @Test
    void everythingElseCounts() {
        assertNotEquals(DataFingerprint.of(VOICE), DataFingerprint.of(VOICE.withMeta("sampleRate", 44100)));
        assertNotEquals(DataFingerprint.of(VOICE),
                DataFingerprint.of(StackElement.signal(List.of(0.6, 0.5)).withMeta("sampleRate", 8000)));
        assertNotEquals(DataFingerprint.of(StackElement.signal(List.of(1.0))),
                DataFingerprint.of(StackElement.vector(List.of(1.0))));
        assertNotEquals(DataFingerprint.of(dataset(List.of(List.of(1, 2)), List.of(List.of(3)))),
                DataFingerprint.of(dataset(List.of(List.of(1)), List.of(List.of(2, 3)))));
    }
}
