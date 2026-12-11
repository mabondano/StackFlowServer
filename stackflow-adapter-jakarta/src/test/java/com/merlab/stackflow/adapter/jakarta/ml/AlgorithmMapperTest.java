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

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.ml.AlgorithmDTO;
import com.merlab.stackflow.contract.ml.AlgorithmResultDTO;
import com.merlab.stackflow.contract.ml.ExampleDTO;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.CatalogQuery;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AlgorithmMapperTest {

    private static CatalogEntry entry(String id) {
        return new CatalogEntry(id, CatalogEntry.Kind.EXAMPLE, List.of("alias"), "Name", "Clustering", "Groups points",
                "IMPLEMENTED", List.of("k"), true);
    }

    @Test
    void anEmptyParameterDoesNotFilter() {
        assertEquals(CatalogQuery.ALL, AlgorithmMapper.toQuery("", null, " "));
        assertEquals(new CatalogQuery("k means", "ml", "EXPERIMENTAL"),
                AlgorithmMapper.toQuery(" k means ", "ml", "EXPERIMENTAL"));
    }

    @Test
    void entries() {
        assertEquals(new AlgorithmDTO("a", List.of("alias"), "Name", "Clustering", "Groups points", "IMPLEMENTED",
                List.of("k"), true), AlgorithmMapper.toDTO(entry("a")));
        assertEquals(new PageDTO<>(List.of(new ExampleDTO("b", "Clustering", "Groups points")), 3, 1, 1),
                AlgorithmMapper.toPage(List.of(entry("a"), entry("b"), entry("c")), AlgorithmMapper::toExampleDTO, 1, 1));
    }

    @Test
    void theResultOfADemo() {
        assertEquals(new AlgorithmResultDTO(true, "k=3", null, null),
                AlgorithmMapper.toResultDTO(Map.of("success", true, "consoleOutput", "k=3")));
        assertEquals("<html>", AlgorithmMapper.toResultDTO(
                Map.of("success", true, "consoleOutput", "", "chartHtml", "<html>")).chartHtml());
    }
}
