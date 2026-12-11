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
package com.merlab.stackflow.contract.stack;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

/**
 * Body of {@code POST /stack/evaluate}: evaluates a whole RPN expression with the {@code RPNParser} of
 * MerLabCore (DISENO_REVISION_2 §5 and §12), without a stack session.
 *
 * <p>{@code inputs} are pushed first, bottom first; then the tokens of {@code expression} run from left to
 * right. Data enters through {@code inputs}, or through {@code variables}, which the expression calls by name; numbers
 * inside the expression (e.g. {@code 0.2}), {@code true}, {@code false} and texts in quotes are literals. {@code pad}
 * makes the next {@code +} fill up the shorter signal with zeros. An unknown token or an operation that cannot work
 * with its arguments gives 400.
 * Every operation of MerLabCore is accepted, also {@code plot} and {@code save} (DA-008).</p>
 *
 * <p>Example: {@code {"expression":"a b + mean","variables":{"a":{"type":"SIGNAL","value":[1,2,3]},
 * "b":{"type":"SIGNAL","value":[4,5,6]}}}}</p>
 *
 * @param expression RPN expression, tokens separated by spaces; at most {@value #MAX_EXPRESSION_LENGTH} characters
 * @param inputs     initial stack, bottom first; at most 64 elements; optional
 * @param variables  values by name, at most 64; a name starts with a letter and is no operation; optional
 */
public record RpnEvaluateDTO(
        @NotBlank @Size(max = MAX_EXPRESSION_LENGTH) String expression,
        @Size(max = 64) List<@NotNull @Valid StackElementDTO> inputs,
        @Size(max = 64) Map<@Pattern(regexp = NAME_PATTERN) String, @NotNull @Valid StackElementDTO> variables) {

    /** Longest expression accepted. */
    public static final int MAX_EXPRESSION_LENGTH = 4_000;

    /** Name of a variable. */
    public static final String NAME_PATTERN = "[A-Za-z][A-Za-z0-9_]{0,63}";

    /** Without variables. */
    public RpnEvaluateDTO(String expression, List<StackElementDTO> inputs) {
        this(expression, inputs, null);
    }
}
