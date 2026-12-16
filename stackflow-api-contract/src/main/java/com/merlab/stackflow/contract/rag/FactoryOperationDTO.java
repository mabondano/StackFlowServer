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
package com.merlab.stackflow.contract.rag;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * A step of a recipe in {@link FactoryCatalogDTO}. It takes the result of the step before, so {@code inputType} must be
 * the {@code outputType} of that one; the first step takes a {@code question-request}.
 */
public record FactoryOperationDTO(
        @NotBlank String id,
        @NotBlank String inputType,
        @NotBlank String outputType,
        @NotNull List<@NotBlank String> requiredParameters,
        @NotNull List<@NotBlank String> optionalParameters) {
}
