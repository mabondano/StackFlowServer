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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A table of named numeric columns, as CSV and JSON give it (F3.2), turned into the element the import asks for:
 * one column as a {@code SIGNAL}, or the chosen columns as a {@code DATASET} (all of them as inputs; the names go to
 * meta {@code columns}, and meta {@code targets} is empty).
 */
record Table(List<String> columns, List<List<Double>> rows) {

    static final String COLUMNS = "columns";

    StackElement as(ElementType target, Map<String, Object> options) {
        List<String> chosen = ImportOptions.names(options, COLUMNS);
        for (String name : chosen) {
            if (!columns.contains(name)) {
                throw ImportOptions.invalid("options." + COLUMNS, "there is no column " + name + "; the file has "
                        + columns);
            }
        }
        if (rows.isEmpty()) {
            throw new ValidationFailedException("The file has no rows");
        }
        List<String> kept = chosen.isEmpty() ? columns : chosen;
        if (target == ElementType.SIGNAL && kept.size() == 1 || target != ElementType.SIGNAL) {
            for (String name : kept) {
                int c = columns.indexOf(name);
                if (rows.stream().anyMatch(row -> Double.isNaN(row.get(c)))) {
                    throw ImportOptions.invalid("options." + COLUMNS, "column " + name + " has values that are not "
                            + "numbers; choose the numeric columns");
                }
            }
        }
        if (target == ElementType.SIGNAL) {
            if (chosen.size() > 1 || chosen.isEmpty() && columns.size() != 1) {
                throw ImportOptions.invalid("options." + COLUMNS, "a signal is one column; name it, from " + columns);
            }
            int column = chosen.isEmpty() ? 0 : columns.indexOf(chosen.get(0));
            return new StackElement(ElementType.SIGNAL, null, rows.stream().map(row -> row.get(column)).toList(),
                    Map.of("name", columns.get(column), "column", columns.get(column)));
        }
        List<Integer> at = kept.stream().map(columns::indexOf).toList();
        List<List<Double>> inputs = new ArrayList<>(rows.size());
        List<List<Double>> targets = new ArrayList<>(rows.size());
        for (List<Double> row : rows) {
            inputs.add(at.stream().map(row::get).toList());
            targets.add(List.of());
        }
        return new StackElement(ElementType.DATASET, null, Map.of("inputs", inputs, "targets", targets),
                Map.of(COLUMNS, kept, "targets", List.of()));
    }

    /** A value of the file as a number. */
    static double number(String text, int row, String column) {
        try {
            return Double.parseDouble(text.strip());
        } catch (NumberFormatException ex) {
            throw new ValidationFailedException("Row " + row + ", column " + column + " is not a number: '" + text
                    + "'; choose the numeric columns with the option columns");
        }
    }
}
