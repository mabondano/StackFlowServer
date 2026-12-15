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
package com.merlab.stackflow.scenario;

import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/**
 * What a user writes into a scenario (GSM5.2).
 *
 * @param projectId       {@code null} for a draft without a program
 * @param pipelineVersion {@code null} for the version in use now
 * @param data            stored data, the last one on top of the stack
 * @param config          named values for the program
 * @param stackSnapshot   values below {@code data}, bottom first
 */
public record ScenarioContent(String name, String description, Long projectId, Integer pipelineVersion, List<Data> data,
        Map<String, Object> config, List<StackElement> stackSnapshot) {

    /**
     * @param ref  such as {@code signal:12}
     * @param role what it is for; may be {@code null}
     */
    public record Data(String ref, String role) {
    }
}
