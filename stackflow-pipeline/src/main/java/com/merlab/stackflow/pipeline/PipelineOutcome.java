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

import com.merlab.stackflow.domain.merlynix.ProgramAlert;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/**
 * What came out of a program (GSM3.1).
 *
 * @param stack   the final stack, bottom first
 * @param metrics named numbers of the algorithms; if two steps give the same name, the later one counts
 * @param saved   references of everything that was stored, in order
 * @param alerts what the Merlynix programs in it say (N2.2); usually empty
 */
public record PipelineOutcome(List<StackElement> stack, Map<String, Double> metrics, List<String> saved,
        List<ProgramAlert> alerts) {

    public PipelineOutcome {
        stack = List.copyOf(stack);
        saved = List.copyOf(saved);
        alerts = List.copyOf(alerts);
    }

    /** Without alerts. */
    public PipelineOutcome(List<StackElement> stack, Map<String, Double> metrics, List<String> saved) {
        this(stack, metrics, saved, List.of());
    }
}
