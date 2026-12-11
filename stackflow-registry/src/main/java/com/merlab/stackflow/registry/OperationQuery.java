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
package com.merlab.stackflow.registry;

import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * What to look for in the {@link OperationRegistry}; all conditions apply together.
 *
 * @param text     words that must all appear in token, name, category or description, in any case; {@code null} for all
 * @param category the whole name of the category, in any case; {@code null} for all
 * @param source   {@code null} for all
 */
public record OperationQuery(String text, String category, OperationSource source) {

    boolean matches(OperationDescriptor operation) {
        if (source != null && source != operation.source()) {
            return false;
        }
        if (category != null && !category.equalsIgnoreCase(operation.category())) {
            return false;
        }
        if (text == null) {
            return true;
        }
        String all = lower(String.join(" ", operation.token(), operation.name(), operation.category(),
                operation.description() == null ? "" : operation.description()));
        return Stream.of(lower(text).trim().split("\\s+")).allMatch(all::contains);
    }

    private static String lower(String text) {
        return text.toLowerCase(Locale.ROOT);
    }
}
