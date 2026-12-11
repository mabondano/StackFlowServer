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
package com.merlab.stackflow.adapter.jakarta.ml;

import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.ml.AlgorithmDTO;
import com.merlab.stackflow.contract.ml.AlgorithmResultDTO;
import com.merlab.stackflow.contract.ml.ExampleDTO;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.CatalogQuery;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** {@code /ml} (E4.3): parameters → {@link CatalogQuery}, {@code domain.ml} → DTOs. Pure Java (R8). */
public final class AlgorithmMapper {

    private AlgorithmMapper() {
    }

    /** An empty parameter does not filter (Swagger UI may send one). */
    public static CatalogQuery toQuery(String text, String category, String status) {
        return new CatalogQuery(filled(text), filled(category), filled(status));
    }

    public static AlgorithmDTO toDTO(CatalogEntry entry) {
        return new AlgorithmDTO(entry.id(), entry.aliases(), entry.name(), entry.category(), entry.description(),
                entry.status(), entry.parameters(), entry.executable());
    }

    public static ExampleDTO toExampleDTO(CatalogEntry entry) {
        return new ExampleDTO(entry.id(), entry.category(), entry.description());
    }

    /** One page of all that was found. */
    public static <T> PageDTO<T> toPage(List<CatalogEntry> found, Function<CatalogEntry, T> converter, int offset,
            int limit) {
        return new PageDTO<>(found.stream().skip(offset).limit(limit).map(converter).toList(), found.size(), offset, limit);
    }

    /** @param value result of the job {@code ML_EXAMPLE}, a map with the fields of the DTO */
    public static AlgorithmResultDTO toResultDTO(Object value) {
        Map<?, ?> result = (Map<?, ?>) value;
        return new AlgorithmResultDTO(Boolean.TRUE.equals(result.get("success")), (String) result.get("consoleOutput"),
                (String) result.get("chartHtml"), null);
    }

    private static String filled(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
