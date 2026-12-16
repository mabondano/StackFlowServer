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
package com.merlab.stackflow.domain.rag;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What the engine checked in an answer. The server adds no check of its own.
 *
 * @param validation result of the validation; may be {@code null}
 * @param security   result of the security check; may be {@code null}
 * @param quality    named measures, in the order of the engine
 */
public record RagAudit(String validation, String security, Map<String, Object> quality) {

    public RagAudit {
        quality = quality == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(quality));
    }
}
