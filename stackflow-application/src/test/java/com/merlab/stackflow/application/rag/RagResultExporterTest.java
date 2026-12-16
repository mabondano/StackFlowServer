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
package com.merlab.stackflow.application.rag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link RagResultExporter} (J5.1). */
class RagResultExporterTest {

    private static final Map<String, Object> ANSWER = Map.of("finalOutput", "Every 90 days [S1]", "artifacts", List.of(
            Map.of("type", "SOURCE", "id", "b.md, page 1", "score", 0.5, "text", "Say \"90\"\ndays"),
            Map.of("type", "SOURCE", "id", "a.md", "score", 0)));

    private static String text(String format) {
        return new String(RagResultExporter.file(ANSWER, format), StandardCharsets.UTF_8);
    }

    @Test
    void aFileTakesEveryAnswer() {
        assertTrue(text("JSON").contains("\"finalOutput\" : \"Every 90 days [S1]\""), text("JSON"));
        assertEquals("type,id,score,text\n\"SOURCE\",\"b.md, page 1\",0.5,\"Say \"\"90\"\" days\"\n\"SOURCE\",\"a.md\",0,\n",
                text("CSV"));
    }

    @Test
    void aDatasetTakesTheNumbers() {
        StackElement scores = RagResultExporter.dataset(ANSWER, "CSV");
        assertEquals(ElementType.DATASET, scores.type());
        assertTrue(scores.value().toString().contains("[[0.5], [0.0]]"), scores.value().toString());
        StackElement table = RagResultExporter.dataset(
                Map.of("finalOutput", "[{\"a\":1,\"b\":2},{\"a\":3,\"b\":4}]"), "JSON");
        assertTrue(table.value().toString().contains("[[1.0, 2.0], [3.0, 4.0]]"), table.value().toString());
    }

    @Test
    void withoutNumbersThereIsNoDataset() {
        assertThrows(UnprocessableResultException.class, () -> RagResultExporter.dataset(ANSWER, "JSON"));
        assertThrows(UnprocessableResultException.class, () -> RagResultExporter.dataset(Map.of(), "CSV"));
        assertThrows(UnprocessableResultException.class, () -> RagResultExporter.dataset(Map.of(), "JSON"));
    }
}
