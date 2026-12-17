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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.rag.RagSource;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.storage.importer.CsvImporter;
import com.merlab.stackflow.storage.importer.FileImporter;
import com.merlab.stackflow.storage.importer.JsonImporter;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * The answer of PegasusRAG as a file or as a table for the stack (J5.1). An answer is a map with the fields of
 * {@code RagResponseDTO}, as {@link RagPayload} makes it. A dataset has only numbers, so it takes the numbers there are:
 * a table the answer itself is (JSON), or the scores of the sources (CSV).
 */
final class RagResultExporter {

    static final String JSON = "JSON";

    private static final String SCORE = "score";
    private static final List<String> COLUMNS = List.of("type", "id", SCORE, "text");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private RagResultExporter() {
    }

    /** JSON: the whole answer. CSV: one row per source. */
    static byte[] file(Map<?, ?> answer, String format) {
        if (!JSON.equals(format)) {
            return csv(answer).getBytes(StandardCharsets.UTF_8);
        }
        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsBytes(answer);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("A stored answer is not JSON", e);
        }
    }

    /** @throws UnprocessableResultException if there are no numbers */
    static StackElement dataset(Map<?, ?> answer, String format) {
        boolean json = JSON.equals(format);
        if (!json && sources(answer).isEmpty()) {
            throw new UnprocessableResultException("The answer has no sources for a dataset; take the target FILE", null);
        }
        FileImporter importer = json ? new JsonImporter() : new CsvImporter();
        String table = json ? String.valueOf(answer.get("finalOutput")) : csv(answer);
        try {
            return importer.read(new ByteArrayInputStream(table.getBytes(StandardCharsets.UTF_8)), ElementType.DATASET,
                    json ? Map.of() : Map.of("columns", List.of(SCORE)));
        } catch (ValidationFailedException e) {
            throw new UnprocessableResultException("The answer is no table of numbers for a dataset; take the target FILE. "
                    + e.getMessage(), null);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<?> sources(Map<?, ?> answer) {
        return answer.get("artifacts") instanceof List<?> all
                ? all.stream().filter(one -> !RagSource.FILE.equals(((Map<?, ?>) one).get("type"))).toList() : List.of();
    }

    private static String csv(Map<?, ?> answer) {
        StringBuilder csv = new StringBuilder(String.join(",", COLUMNS)).append('\n');
        for (Object source : sources(answer)) {
            Map<?, ?> cells = (Map<?, ?>) source;
            csv.append(String.join(",", COLUMNS.stream().map(column -> cell(cells.get(column))).toList())).append('\n');
        }
        return csv.toString();
    }

    /** One line per source: the importer of this server reads line by line. */
    private static String cell(Object value) {
        if (value == null) {
            return "";
        }
        return value instanceof Number ? value.toString()
                : '"' + value.toString().replaceAll("\\R", " ").replace("\"", "\"\"") + '"';
    }
}
