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
package com.merlab.stackflow.domain.error;

import java.util.Objects;

/**
 * One detail of an error, for example the field that failed validation or the engine that is missing.
 * The REST layer turns it into {@code ErrorDetailDTO}.
 *
 * @param field   name of the field or key the detail is about; may be {@code null}
 * @param message human-readable text, never {@code null}
 */
public record ErrorDetail(String field, String message) {

    public ErrorDetail {
        Objects.requireNonNull(message, "message");
    }
}
