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

import java.util.List;
import java.util.Map;

/**
 * A MiniTool of PegasusRAG (J11.1).
 *
 * @param parameters what it takes
 */
public record RagTool(String id, List<String> parameters) {

    /** @param file what it made; {@code null} if it makes none */
    public record Result(String message, Map<String, String> metadata, RagDocument file) {
    }
}
