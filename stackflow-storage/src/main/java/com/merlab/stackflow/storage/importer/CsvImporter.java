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

import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A CSV file with a header line (F3.2): its numeric columns as a dataset, or one of them as a signal. Options:
 * {@code delimiter} (default {@code ,}) and {@code columns} (the columns to keep; the one column of a signal).
 * Values may be in double quotes.
 */
public class CsvImporter implements FileImporter {

    static final String DELIMITER = "delimiter";

    @Override
    public boolean supports(ImportFormat format) {
        return format == ImportFormat.CSV;
    }

    @Override
    public Set<String> options() {
        return Set.of(DELIMITER, Table.COLUMNS);
    }

    @Override
    public StackElement read(InputStream content, ElementType target, Map<String, Object> options)
            throws IOException {
        return table(content, options).as(target, options);
    }

    /** The header and the rows, with only the columns that are kept parsed as numbers. */
    static Table table(InputStream content, Map<String, Object> options) throws IOException {
        char delimiter = delimiter(options);
        BufferedReader lines = new BufferedReader(new InputStreamReader(content, StandardCharsets.UTF_8));
        String header = lines.readLine();
        if (header == null) {
            throw new ValidationFailedException("The CSV file is empty");
        }
        List<String> columns = split(header.startsWith("\uFEFF") ? header.substring(1) : header, delimiter);
        List<String> chosen = ImportOptions.names(options, Table.COLUMNS);
        List<List<Double>> rows = new ArrayList<>();
        int number = 1;
        for (String line = lines.readLine(); line != null; line = lines.readLine()) {
            number++;
            if (line.isBlank()) {
                continue;
            }
            List<String> cells = split(line, delimiter);
            if (cells.size() != columns.size()) {
                throw new ValidationFailedException("Line " + number + " has " + cells.size() + " values, the header "
                        + columns.size() + "; check the option delimiter");
            }
            List<Double> row = new ArrayList<>(cells.size());
            for (int c = 0; c < cells.size(); c++) {
                boolean kept = chosen.isEmpty() || chosen.contains(columns.get(c));
                row.add(kept ? Table.number(cells.get(c), number, columns.get(c)) : Double.NaN);
            }
            rows.add(row);
        }
        return new Table(columns, rows);
    }

    private static char delimiter(Map<String, Object> options) {
        String text = ImportOptions.text(options, DELIMITER, ",");
        if ("\\t".equals(text) || "tab".equalsIgnoreCase(text)) {
            return '\t';
        }
        if (text.length() != 1 || text.charAt(0) == '"') {
            throw ImportOptions.invalid("options." + DELIMITER, "must be one character, such as , or ; or tab");
        }
        return text.charAt(0);
    }

    /** The cells of one line; a cell in double quotes may hold the delimiter, and "" is one quote. */
    static List<String> split(String line, char delimiter) {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == delimiter) {
                cells.add(cell.toString().strip());
                cell.setLength(0);
            } else {
                cell.append(c);
            }
        }
        cells.add(cell.toString().strip());
        return cells;
    }
}
