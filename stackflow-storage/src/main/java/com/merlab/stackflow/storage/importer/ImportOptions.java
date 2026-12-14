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

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.util.List;
import java.util.Map;

/** Reads and checks the options of an import (F3). */
public final class ImportOptions {

    private ImportOptions() {
    }

    /** @throws ValidationFailedException for an option the importer does not know */
    public static void check(FileImporter importer, Map<String, Object> options) {
        for (String key : options.keySet()) {
            if (!FileImporter.COMMON_OPTIONS.contains(key) && !importer.options().contains(key)) {
                throw invalid("options." + key, "is not an option of this format; known: "
                        + importer.options().stream().sorted().toList());
            }
        }
    }

    /** A whole number 0 or more, or the default. */
    static int index(Map<String, Object> options, String key, int otherwise) {
        Object value = options.get(key);
        if (value == null) {
            return otherwise;
        }
        try {
            int number = value instanceof Number n && n.doubleValue() == n.intValue() ? n.intValue()
                    : Integer.parseInt(value.toString().strip());
            if (number >= 0) {
                return number;
            }
        } catch (NumberFormatException ex) {
            // the message below
        }
        throw invalid("options." + key, "must be a whole number, 0 or more");
    }

    /** The text, or the default. */
    static String text(Map<String, Object> options, String key, String otherwise) {
        Object value = options.get(key);
        return value == null ? otherwise : value.toString();
    }

    /** A list of names: a JSON list, or text separated by commas; empty if absent. */
    static List<String> names(Map<String, Object> options, String key) {
        Object value = options.get(key);
        if (value == null) {
            return List.of();
        }
        List<?> items = value instanceof List<?> list ? list : List.of(value.toString().split(","));
        return items.stream().map(item -> String.valueOf(item).strip()).filter(name -> !name.isEmpty()).toList();
    }

    static ValidationFailedException invalid(String field, String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail(field, message)));
    }
}
