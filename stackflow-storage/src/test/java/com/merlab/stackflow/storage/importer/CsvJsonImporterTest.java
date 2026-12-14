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
package com.merlab.stackflow.storage.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** F3.2: CSV and JSON files as signals and datasets. */
class CsvJsonImporterTest {

    private static final String HOUSES = "\uFEFFsqft;bedrooms;\"city\"\n750;2;\"Bonn; Nord\"\n800;3;Köln\n\n";

    private static StackElement csv(String text, ElementType target, Map<String, Object> options) throws IOException {
        return new CsvImporter().read(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)), target,
                options);
    }

    private static StackElement json(String text, ElementType target, Map<String, Object> options)
            throws IOException {
        return new JsonImporter().read(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)), target,
                options);
    }

    @Test
    void theNumericColumnsOfACsvFileAsADataset() throws IOException {
        StackElement dataset = csv(HOUSES, ElementType.DATASET, Map.of("delimiter", ";",
                "columns", List.of("sqft", "bedrooms")));
        assertEquals(Map.of("inputs", List.of(List.of(750.0, 2.0), List.of(800.0, 3.0)),
                "targets", List.of(List.of(), List.of())), dataset.value());
        assertEquals(List.of("sqft", "bedrooms"), dataset.meta().get("columns"));
        StackElement signal = csv(HOUSES, ElementType.SIGNAL, Map.of("delimiter", ";", "columns", "bedrooms"));
        assertEquals(List.of(2.0, 3.0), signal.value());
        assertEquals("bedrooms", signal.meta().get("name"));
    }

    @Test
    void wrongCsvFilesSayWhy() throws IOException {
        ValidationFailedException text = assertThrows(ValidationFailedException.class,
                () -> csv(HOUSES, ElementType.DATASET, Map.of("delimiter", ";")));
        assertTrue(text.getMessage().contains("column city is not a number"), text.getMessage());
        ValidationFailedException lines = assertThrows(ValidationFailedException.class,
                () -> csv("a;b\n1,2;3\n", ElementType.DATASET, Map.of()));
        assertTrue(lines.getMessage().contains("check the option delimiter"), lines.getMessage());
        assertThrows(ValidationFailedException.class, () -> csv(HOUSES, ElementType.SIGNAL, Map.of("delimiter", ";",
                "columns", "sqft,bedrooms")));
        assertThrows(ValidationFailedException.class, () -> csv(HOUSES, ElementType.SIGNAL, Map.of("delimiter", ";",
                "columns", "price")));
        assertThrows(ValidationFailedException.class, () -> csv("a,b\n", ElementType.DATASET, Map.of()));
        assertThrows(ValidationFailedException.class, () -> csv("a\n1\n", ElementType.DATASET,
                Map.of("delimiter", ";;")));
        assertEquals(List.of(List.of(1.0, 2.0)), ((Map<?, ?>) csv("a\tb\n1\t2\n", ElementType.DATASET,
                Map.of("delimiter", "tab")).value()).get("inputs"));
    }

    @Test
    void jsonSignals() throws IOException {
        assertEquals(List.of(1.0, 2.5), json("[1, 2.5]", ElementType.SIGNAL, Map.of()).value());
        StackElement signal = json("{\"values\":[0.1,0.2],\"unit\":\"V\",\"sampleRate\":100}",
                ElementType.SIGNAL, Map.of());
        assertEquals(List.of(0.1, 0.2), signal.value());
        assertEquals("V", signal.meta().get("unit"));
        assertEquals(100.0, signal.meta().get("sampleRate"));
        assertThrows(ValidationFailedException.class, () -> json("[1, 2]", ElementType.DATASET, Map.of()));
        assertThrows(ValidationFailedException.class, () -> json("[1, \"x\"]", ElementType.SIGNAL, Map.of()));
        assertThrows(ValidationFailedException.class, () -> json("{\"a\":", ElementType.SIGNAL, Map.of()));
    }

    @Test
    void jsonTables() throws IOException {
        StackElement objects = json("[{\"open\":1.1,\"close\":1.2},{\"open\":1.2,\"close\":1.15}]",
                ElementType.DATASET, Map.of());
        assertEquals(List.of("open", "close"), objects.meta().get("columns"));
        assertEquals(List.of(List.of(1.1, 1.2), List.of(1.2, 1.15)), ((Map<?, ?>) objects.value()).get("inputs"));
        StackElement page = json("{\"datasetId\":3,\"columns\":[\"open\",\"close\"],\"rows\":[[1,2],[3,4]]}",
                ElementType.SIGNAL, Map.of("columns", List.of("close")));
        assertEquals(List.of(2.0, 4.0), page.value());
        StackElement stack = json("{\"inputs\":[[0,1]],\"targets\":[[1]]}", ElementType.DATASET, Map.of());
        assertEquals(List.of(List.of(1.0)), ((Map<?, ?>) stack.value()).get("targets"));
        assertThrows(ValidationFailedException.class, () -> json("[{\"a\":1},{\"b\":2}]", ElementType.DATASET,
                Map.of()));
        assertThrows(ValidationFailedException.class, () -> json("[{\"a\":\"x\"}]", ElementType.DATASET,
                Map.of()));
        assertThrows(ValidationFailedException.class, () -> json("{\"x\":1}", ElementType.DATASET, Map.of()));
    }
}
