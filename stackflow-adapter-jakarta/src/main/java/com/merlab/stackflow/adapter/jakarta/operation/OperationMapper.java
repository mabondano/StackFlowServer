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

import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.operation.OperationDTO;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.registry.OperationQuery;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** {@code /operations} (E3.2): parameters → {@link OperationQuery}, {@code domain.operation} → DTOs. Pure Java (R8). */
public final class OperationMapper {

    private OperationMapper() {
    }

    /**
     * An empty parameter does not filter (Swagger UI may send one).
     *
     * @throws ValidationFailedException (400) if {@code source} is unknown
     */
    public static OperationQuery toQuery(String text, String category, String source) {
        return new OperationQuery(filled(text), filled(category), source(filled(source)));
    }

    public static OperationDTO toDTO(OperationDescriptor operation) {
        return new OperationDTO(operation.token(), operation.name(), operation.category(), operation.arity(),
                operation.description(), operation.example(), operation.source().name(), operation.sideEffects());
    }

    /** One page of all that was found. */
    public static PageDTO<OperationDTO> toPage(List<OperationDescriptor> found, int offset, int limit) {
        return new PageDTO<>(found.stream().skip(offset).limit(limit).map(OperationMapper::toDTO).toList(), found.size(),
                offset, limit);
    }

    private static OperationSource source(String text) {
        if (text == null) {
            return null;
        }
        return Arrays.stream(OperationSource.values()).filter(source -> source.name().equals(text)).findFirst()
                .orElseThrow(() -> new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("source",
                        "must be one of " + Arrays.stream(OperationSource.values()).map(Enum::name)
                                .collect(Collectors.joining(", "))))));
    }

    private static String filled(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
