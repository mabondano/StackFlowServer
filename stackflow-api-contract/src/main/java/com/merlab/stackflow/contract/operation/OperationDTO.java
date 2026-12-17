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
package com.merlab.stackflow.contract.operation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * One entry of the unified operation registry ({@code GET /operations?q=&category=&source=},
 * {@code GET /operations/{token}}): the fields of {@code OperationDescriptor} (DISENO_REVISION_2 §5).
 *
 * <p>The registry joins the MerLabCore RPN operations and the ML algorithms of its catalog (and, later,
 * plugins and Merlynix). Tokens such as {@code +} or {@code /} must be URL-encoded when used in the path.</p>
 *
 * <p>Example: {@code {"token":"fft","name":"fft","category":"Transform","arity":1,
 * "description":"Computes the FFT of a signal (radix-2).","example":"sig1 fft","source":"MERLABCORE_RPN",
 * "sideEffects":false}}</p>
 *
 * @param token       what is written in an RPN expression or used to execute it; no spaces, at most 100 characters.
 *                    For an algorithm, the full name of its class
 * @param name        readable name
 * @param category    group used for filtering, e.g. {@code Transform}, {@code Statistics}, {@code ml}
 * @param arity       number of stack elements it takes as input; 0 for algorithms, which do not work on a stack
 * @param description what it does; optional
 * @param example     sample RPN expression using it; optional
 * @param source      where it comes from: {@code MERLABCORE_RPN}, {@code STACK},
 *                    {@code MERLABCORE_ALGORITHM}, {@code PLUGIN}
 *                    or {@code MERLYNIX}
 * @param sideEffects whether it changes something outside the stack (writes data, calls a remote engine)
 */
public record OperationDTO(
        @NotBlank @Size(max = 100) @Pattern(regexp = "\\S+") String token,
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 100) String category,
        @PositiveOrZero int arity,
        String description,
        String example,
        @NotBlank @Pattern(regexp = SOURCE_PATTERN) String source,
        boolean sideEffects) {

    /** Regular expression that accepts exactly one operation source. */
    public static final String SOURCE_PATTERN = "MERLABCORE_RPN|STACK|MERLABCORE_ALGORITHM|PLUGIN|MERLYNIX";
}
