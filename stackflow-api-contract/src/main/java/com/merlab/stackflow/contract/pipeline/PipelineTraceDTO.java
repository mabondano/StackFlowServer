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
package com.merlab.stackflow.contract.pipeline;

import com.merlab.stackflow.contract.stack.StackElementDTO;
import java.util.List;

/**
 * Answer of {@code POST /projects/{id}/pipeline/trace}: the stack before the first step and after each one, bottom first.
 *
 * @param start what lies on the stack at the beginning
 * @param steps the steps that were done; if one fails, it is the last
 */
public record PipelineTraceDTO(List<StackElementDTO> start, List<StepDTO> steps) {

    /**
     * One step.
     *
     * @param index     its place, from 0
     * @param kind      its kind, such as {@code RPN}
     * @param operation what it does
     * @param stack     what lies on the stack now; {@code null} if it failed
     * @param message   why it failed; {@code null} otherwise
     */
    public record StepDTO(int index, String kind, String operation, List<StackElementDTO> stack, String message) {
    }
}
