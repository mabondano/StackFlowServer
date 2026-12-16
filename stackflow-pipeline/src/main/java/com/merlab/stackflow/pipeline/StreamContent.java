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
package com.merlab.stackflow.pipeline;

import java.util.Map;

/**
 * What a user decides about a stream.
 *
 * @param description     {@code null} without one
 * @param sourceType      {@code REST}, {@code WEBSOCKET} or {@code MESSAGING}
 * @param windowType      {@code TUMBLING} or {@code SLIDING}, as the user wrote it
 * @param pipelineVersion {@code null} for the one in use now
 * @param config          values the program uses, such as {@code window}
 * @param retentionDays   how long the results stay
 */
public record StreamContent(String name, String description, String sourceType, String windowType, WindowSpec window,
        long projectId, Integer pipelineVersion, Map<String, Object> config, int retentionDays, Map<String, Object> source) {

    public StreamContent {
        config = config == null ? Map.of() : config;
        source = source == null ? Map.of() : source;
    }
}
