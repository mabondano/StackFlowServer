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

import static com.merlab.stackflow.domain.operation.OperationSource.MERLABCORE_ALGORITHM;
import static com.merlab.stackflow.domain.operation.OperationSource.MERLABCORE_RPN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.ports.MerLabCorePort;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OperationRegistryBeanTest {

    private final MerLabCorePort merLabCore = mock(MerLabCorePort.class);
    private OperationRegistry registry;

    private static OperationDescriptor operation(String token, String category, String description, OperationSource source) {
        return new OperationDescriptor(token, token, category, 1, description, null, source, false);
    }

    @BeforeEach
    void fill() {
        when(merLabCore.listRpnOperations()).thenReturn(List.of(
                operation("lpf", "Filter", "Low-pass filter of a signal", MERLABCORE_RPN),
                operation("mean", "Statistics", "Mean of a signal", MERLABCORE_RPN)));
        when(merLabCore.listAlgorithms()).thenReturn(List.of(
                operation("x.KMeans", "ml", null, MERLABCORE_ALGORITHM)));
        registry = new OperationRegistryBean(merLabCore);
    }

    private List<String> search(String text, String category, OperationSource source) {
        return registry.search(new OperationQuery(text, category, source)).stream().map(OperationDescriptor::token).toList();
    }

    @Test
    void findsByTextCategoryAndSource() {
        assertEquals(List.of("lpf", "mean", "x.KMeans"), search(null, null, null));
        assertEquals(List.of("lpf", "mean"), search("SIGNAL", null, null));
        assertEquals(List.of("lpf"), search(" signal  low ", null, null), "all words, in any order");
        assertEquals(List.of("x.KMeans"), search("kmeans", null, null), "without a description");
        assertEquals(List.of("mean"), search(null, "statistics", null));
        assertEquals(List.of(), search(null, "stat", null), "a category is named in full");
        assertEquals(List.of("x.KMeans"), search(null, null, MERLABCORE_ALGORITHM));
        assertEquals(List.of(), search("mean of", null, MERLABCORE_ALGORITHM));
    }

    @Test
    void getsOneAndCounts() {
        assertEquals("Filter", registry.get("lpf").category());
        assertEquals("Operation not found: LPF",
                assertThrows(NotFoundException.class, () -> registry.get("LPF")).getMessage());
        assertEquals(2, registry.count(MERLABCORE_RPN));
        assertEquals(0, registry.count(OperationSource.PLUGIN));
    }

    @Test
    void aTokenBelongsToOneOperation() {
        when(merLabCore.listAlgorithms()).thenReturn(List.of(operation("lpf", "ml", null, MERLABCORE_ALGORITHM)));
        assertThrows(IllegalStateException.class, () -> new OperationRegistryBean(merLabCore));
    }
}
