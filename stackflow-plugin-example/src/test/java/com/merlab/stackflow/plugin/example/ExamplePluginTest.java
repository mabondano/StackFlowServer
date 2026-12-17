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
package com.merlab.stackflow.plugin.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.plugin.PluginOperation;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ExamplePluginTest {

    private static final StackElement SIGNAL = StackElement.signal(List.of(1.0, 3.0, 5.0));

    @Test
    void countsTheValuesAboveALimit() {
        PluginOperation above = new ExamplePlugin().operations().get(0);
        assertEquals(List.of(StackElement.scalar(2)), above.calculation().apply(List.of(SIGNAL, StackElement.scalar(2))));
        assertThrows(IllegalArgumentException.class, () -> above.calculation().apply(List.of(SIGNAL, SIGNAL)));
    }

    @Test
    void readsOneNumberPerLine() throws IOException {
        assertEquals(SIGNAL, read("volts\n1\n\n3.0\n5\n", Map.of("skip", 1)));
        assertEquals("Line 2 is no number", assertThrows(IllegalArgumentException.class,
                () -> read("1\nx\n", Map.of())).getMessage());
        assertThrows(IllegalArgumentException.class, () -> read("", Map.of()));
    }

    private static StackElement read(String text, Map<String, Object> options) throws IOException {
        return new LinesImporter().read(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)),
                ElementType.SIGNAL, options);
    }
}
