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
import static org.junit.jupiter.api.Assertions.assertNull;

import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.ml.AlgorithmActionDTO;
import com.merlab.stackflow.contract.ml.AlgorithmActionResultDTO;
import com.merlab.stackflow.contract.ml.AlgorithmCallDTO;
import com.merlab.stackflow.contract.ml.AlgorithmDTO;
import com.merlab.stackflow.contract.ml.AlgorithmInputDTO;
import com.merlab.stackflow.contract.ml.AlgorithmResultDTO;
import com.merlab.stackflow.contract.ml.AlgorithmRunDTO;
import com.merlab.stackflow.contract.ml.ExampleDTO;
import com.merlab.stackflow.domain.ml.AlgorithmShape;
import com.merlab.stackflow.domain.ml.AlgorithmShape.Call;
import com.merlab.stackflow.domain.ml.AlgorithmShape.Input;
import com.merlab.stackflow.domain.ml.CatalogEntry;
import com.merlab.stackflow.domain.ml.CatalogQuery;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    void whatAnAlgorithmAsksFor() {
        Input input = new Input("k", "integer");
        AlgorithmInputDTO dto = new AlgorithmInputDTO("k", "integer");
        AlgorithmDTO algorithm = AlgorithmMapper.toDTO(entry("a"), Optional.of(new AlgorithmShape(
                List.of(new Call("new", List.of(input))), List.of(new Call("fit", List.of(input)),
                        new Call("train", List.of(), List.of(input))))));
        assertEquals(List.of(new AlgorithmCallDTO("new", List.of(dto), null, null)), algorithm.create());
        assertEquals(List.of(new AlgorithmCallDTO("fit", null, List.of(dto), null),
                new AlgorithmCallDTO("train", null, List.of(), List.of(dto))), algorithm.actions());
        assertNull(AlgorithmMapper.toDTO(entry("a"), Optional.empty()).create());
    }

    @Test
    void aRun() {
        assertEquals(Map.of("algorithm", "a", "actions", List.of()),
                AlgorithmMapper.toPayload("a", new AlgorithmRunDTO(null, "", null, "sync")));
        assertEquals(Map.of("algorithm", "a", "create", "randomModel", "params", Map.of("k", 2), "actions",
                List.of(Map.of("name", "fit", "data", Map.of("x", 1), "trainer", "T", "trainerParams", Map.of("r", 1),
                        "errorEvery", 5), Map.of("name", "reset"))),
                AlgorithmMapper.toPayload("a", new AlgorithmRunDTO(Map.of("k", 2), "randomModel", List.of(
                        new AlgorithmActionDTO("fit", Map.of("x", 1), "T", Map.of("r", 1), 5),
                        new AlgorithmActionDTO("reset", null, null, null, null)), null)));
        assertEquals(new AlgorithmResultDTO(true, null, null, List.of(new AlgorithmActionResultDTO("train", 3, null),
                new AlgorithmActionResultDTO("train", null, List.of(0.5))), Map.of("k", 2)),
                AlgorithmMapper.toResultDTO(Map.of("success", true, "results", List.of(Map.of("name", "train", "value", 3),
                        Map.of("name", "train", "errors", List.of(0.5))), "state", Map.of("k", 2))));
    }

    @Test
    void theResultOfADemo() {
        assertEquals(new AlgorithmResultDTO(true, "k=3", null, null, null),
                AlgorithmMapper.toResultDTO(Map.of("success", true, "consoleOutput", "k=3")));
        assertEquals("<html>", AlgorithmMapper.toResultDTO(
                Map.of("success", true, "consoleOutput", "", "chartHtml", "<html>")).chartHtml());
    }
}
