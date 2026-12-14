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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A JSON file (F3.2). As a signal: a list of numbers, or an object with {@code values} (its other numbers and texts go
 * to meta). As a table: a list of objects with the same keys, or an object with {@code columns} and {@code rows}
 * (the form of {@code GET /datasets/{id}/data}); option {@code columns} as in CSV. An object with {@code inputs} and
 * {@code targets} is a dataset as the stack has it.
 */
public class JsonImporter implements FileImporter {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Override
    public boolean supports(ImportFormat format) {
        return format == ImportFormat.JSON;
    }

    @Override
    public Set<String> options() {
        return Set.of(Table.COLUMNS);
    }

    @Override
    public StackElement read(InputStream content, ElementType target, Map<String, Object> options)
            throws IOException {
        JsonNode root;
        try {
            root = JSON.readTree(content);
        } catch (JsonProcessingException ex) {
            throw new ValidationFailedException("The file is not JSON: " + ex.getOriginalMessage());
        }
        if (root == null) {
            throw new ValidationFailedException("The JSON file is empty");
        }
        if (root.isArray() && (root.isEmpty() || root.get(0).isNumber())) {
            return signal(root, Map.of(), target);
        }
        if (root.isObject() && root.has("values")) {
            Map<String, Object> meta = new LinkedHashMap<>();
            root.fields().forEachRemaining(field -> {
                if (field.getValue().isNumber()) {
                    meta.put(field.getKey(), field.getValue().doubleValue());
                } else if (field.getValue().isTextual()) {
                    meta.put(field.getKey(), field.getValue().textValue());
                }
            });
            return signal(root.get("values"), meta, target);
        }
        if (root.isObject() && root.has("inputs") && root.has("targets")) {
            if (target != ElementType.DATASET) {
                throw new ValidationFailedException("inputs and targets make a dataset, not a signal");
            }
            @SuppressWarnings("unchecked") // a JSON object
            Map<String, Object> value = JSON.convertValue(root, Map.class);
            return new StackElement(ElementType.DATASET, null, Map.of("inputs", value.get("inputs"),
                    "targets", value.get("targets")), Map.of());
        }
        return table(root).as(target, options);
    }

    private static StackElement signal(JsonNode values, Map<String, Object> meta, ElementType target) {
        if (target != ElementType.SIGNAL) {
            throw new ValidationFailedException("A list of numbers makes a signal; a dataset needs a list of objects "
                    + "or columns and rows");
        }
        if (!values.isArray() || values.isEmpty()) {
            throw new ValidationFailedException("values must be a list with at least one number");
        }
        List<Double> numbers = new ArrayList<>(values.size());
        for (int i = 0; i < values.size(); i++) {
            numbers.add(Table.number(values.get(i).asText(), i + 1, "values"));
        }
        return new StackElement(ElementType.SIGNAL, null, numbers, meta);
    }

    private static Table table(JsonNode root) {
        if (root.isObject() && root.has("columns") && root.has("rows")) {
            List<String> columns = new ArrayList<>();
            root.get("columns").forEach(name -> columns.add(name.asText()));
            List<List<Double>> rows = new ArrayList<>();
            int number = 0;
            for (JsonNode row : root.get("rows")) {
                number++;
                if (!row.isArray() || row.size() != columns.size()) {
                    throw new ValidationFailedException("Row " + number + " needs " + columns.size() + " values");
                }
                List<Double> values = new ArrayList<>();
                for (int c = 0; c < columns.size(); c++) {
                    values.add(Table.number(row.get(c).asText(), number, columns.get(c)));
                }
                rows.add(values);
            }
            return new Table(columns, rows);
        }
        if (root.isArray() && root.get(0).isObject()) {
            List<String> columns = new ArrayList<>();
            root.get(0).fieldNames().forEachRemaining(columns::add);
            List<List<Double>> rows = new ArrayList<>();
            int number = 0;
            for (JsonNode object : root) {
                number++;
                List<Double> values = new ArrayList<>();
                Iterator<String> names = columns.iterator();
                while (names.hasNext()) {
                    String name = names.next();
                    JsonNode value = object.get(name);
                    if (value == null) {
                        throw new ValidationFailedException("Object " + number + " has no " + name);
                    }
                    values.add(value.isNumber() ? value.doubleValue() : Double.NaN);
                }
                rows.add(values);
            }
            return new Table(columns, rows);
        }
        throw new ValidationFailedException("This JSON is neither a list of numbers, an object with values, a list "
                + "of objects, nor an object with columns and rows");
    }
}
