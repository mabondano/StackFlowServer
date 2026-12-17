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
 * What the deletion of a use case would do (J8.3).
 *
 * @param revision for {@link FactoryDeactivationDTO}
 * @param removes  what the cleanup removes
 * @param keeps    what stays
 */
public record FactoryDeletionDTO(@NotBlank String useCaseId, @NotBlank String title, @NotBlank String revision,
        @NotNull List<String> removes, @NotNull List<String> keeps) {
}
