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
package com.merlab.stackflow.contract.common;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

/**
 * One page of a list (signals, jobs, algorithms, ...).
 *
 * <p>Example: {@code GET /jobs?offset=50&limit=50} answers
 * {@code {"items":[...],"total":137,"offset":50,"limit":50}}.</p>
 *
 * @param items  the elements of this page (at most {@code limit})
 * @param total  number of elements in the whole list
 * @param offset position of the first element of this page, starting at 0
 * @param limit  page size requested (1 to {@value PageRequestParams#MAX_LIMIT})
 * @param <T>    type of the elements, a DTO
 */
public record PageDTO<T>(
        @NotNull List<@Valid T> items,
        @PositiveOrZero long total,
        @PositiveOrZero int offset,
        @Min(1) @Max(PageRequestParams.MAX_LIMIT) int limit) {
}
