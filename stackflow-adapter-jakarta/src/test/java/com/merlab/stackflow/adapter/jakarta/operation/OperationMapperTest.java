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
package com.merlab.stackflow.adapter.jakarta.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.operation.OperationDTO;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.registry.OperationQuery;
import java.util.List;
import org.junit.jupiter.api.Test;

class OperationMapperTest {

    private static OperationDescriptor operation(String token) {
        return new OperationDescriptor(token, "Name", "Filter", 2, "What it does", "a b " + token,
                OperationSource.MERLABCORE_RPN, true);
    }

    @Test
    void anEmptyParameterDoesNotFilter() {
        assertEquals(new OperationQuery(null, null, null), OperationMapper.toQuery("", " ", null));
        assertEquals(new OperationQuery("low pass", "Filter", OperationSource.PLUGIN),
                OperationMapper.toQuery(" low pass ", "Filter", " PLUGIN "));
    }

    @Test
    void anUnknownSourceIsNamed() {
        assertEquals("source", assertThrows(ValidationFailedException.class,
                () -> OperationMapper.toQuery(null, null, "MATLAB")).details().get(0).field());
    }

    @Test
    void onePage() {
        List<OperationDescriptor> found = List.of(operation("a"), operation("b"), operation("c"));
        OperationDTO c = new OperationDTO("c", "Name", "Filter", 2, "What it does", "a b c", "MERLABCORE_RPN", true);
        assertEquals(new PageDTO<>(List.of(c), 3, 2, 2), OperationMapper.toPage(found, 2, 2));
        assertEquals(new PageDTO<>(List.of(), 3, 9, 2), OperationMapper.toPage(found, 9, 2));
    }
}
