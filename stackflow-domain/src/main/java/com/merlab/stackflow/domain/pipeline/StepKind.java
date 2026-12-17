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
package com.merlab.stackflow.domain.pipeline;

/** What a step of a pipeline does (GSM2.1). */
public enum StepKind {

    /** Puts stored data on the stack. */
    LOAD,

    /** Calculates an RPN operation or a short RPN expression. */
    RPN,

    /** Runs an algorithm of MerLabCore. */
    ALGORITHM,

    /** Stores the top of the stack. */
    SAVE,

    /** Runs the Merlynix program in {@code params.code} (N2.2); {@code operation} is only its name. */
    MERLYNIX
}
