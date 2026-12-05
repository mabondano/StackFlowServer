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

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Paging parameters of a list request ({@code ?offset=&limit=}).
 *
 * <p>The REST resources read the query parameters, use {@link #DEFAULT_OFFSET} and {@link #DEFAULT_LIMIT}
 * when they are missing, and validate the result: a limit above {@link #MAX_LIMIT} is rejected with 400
 * instead of loading huge lists into memory.</p>
 *
 * @param offset position of the first element, starting at 0
 * @param limit  page size, 1 to {@value #MAX_LIMIT}
 */
public record PageRequestParams(
        @PositiveOrZero int offset,
        @Min(1) @Max(MAX_LIMIT) int limit) {

    /** Offset used when the request does not give one. */
    public static final int DEFAULT_OFFSET = 0;

    /** Page size used when the request does not give one. */
    public static final int DEFAULT_LIMIT = 50;

    /** Largest page size a client may request. */
    public static final int MAX_LIMIT = 500;
}
