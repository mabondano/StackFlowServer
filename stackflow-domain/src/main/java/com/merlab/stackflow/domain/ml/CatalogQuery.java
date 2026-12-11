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
package com.merlab.stackflow.domain.ml;

import java.util.Locale;
import java.util.stream.Stream;

/**
 * What to look for in the catalog; all conditions apply together.
 *
 * @param text     words that must all appear in id, name, category or description, in any case; {@code null} for all
 * @param category the whole name of the category, in any case; {@code null} for all
 * @param status   {@code null} for all
 */
public record CatalogQuery(String text, String category, String status) {

    public static final CatalogQuery ALL = new CatalogQuery(null, null, null);

    public boolean matches(CatalogEntry entry) {
        if (status != null && !status.equals(entry.status())) {
            return false;
        }
        if (category != null && !category.equalsIgnoreCase(entry.category())) {
            return false;
        }
        if (text == null) {
            return true;
        }
        String all = lower(String.join(" ", entry.id(), entry.name(), entry.category(), entry.description()));
        return Stream.of(lower(text).trim().split("\\s+")).allMatch(all::contains);
    }

    private static String lower(String text) {
        return text.toLowerCase(Locale.ROOT);
    }
}
