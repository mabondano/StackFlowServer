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
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of {@code POST /stack/evaluate}: evaluates a whole RPN expression with the {@code RPNParser} of
 * MerLabCore (DISENO_REVISION_2 §5 and §12), without a stack session.
 *
 * <p>{@code inputs} are pushed first, bottom first; then the tokens of {@code expression} run from left to
 * right. Data enters through {@code inputs} (inline values or refs such as {@code signal:12}); numbers inside
 * the expression (e.g. {@code 8000}) are literals. A syntax error or an unknown token gives 400.
 * Every operation of MerLabCore is accepted, also {@code plot} and {@code save} (DA-008).</p>
 *
 * <p>Example: {@code {"expression":"norm 8000 lp fft","inputs":[{"type":"SIGNAL","ref":"signal:12"}]}}</p>
 *
 * @param expression RPN expression, tokens separated by spaces; at most {@value #MAX_EXPRESSION_LENGTH} characters
 * @param inputs     initial stack, bottom first; at most 64 elements, may be empty
 */
public record RpnEvaluateDTO(
        @NotBlank @Size(max = MAX_EXPRESSION_LENGTH) String expression,
        @NotNull @Size(max = 64) List<@NotNull @Valid StackElementDTO> inputs) {

    /** Longest expression accepted. */
    public static final int MAX_EXPRESSION_LENGTH = 4_000;
}
