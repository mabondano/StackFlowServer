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
package com.merlab.stackflow.adapter.jakarta.data;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import java.util.List;

/** The checks of offset and limit of a page (F2.4). */
final class Page {

    private Page() {
    }

    static void check(long offset, int limit, int max) {
        if (offset < 0) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("offset", "must be 0 or more")));
        }
        if (limit < 1 || limit > max) {
            throw new ValidationFailedException("Request is invalid",
                    List.of(new ErrorDetail("limit", "must be between 1 and " + max)));
        }
    }
}
