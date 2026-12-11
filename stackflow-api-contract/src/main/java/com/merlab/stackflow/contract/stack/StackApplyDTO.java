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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * Body of {@code POST /stack/sessions/{id}/apply}: applies one operation of the registry to the session stack.
 * The operation takes its {@code arity} elements from the top and pushes its results; the server answers with
 * the new {@link StackSessionDTO}, 400 for an unknown token and 409 if the operation cannot work with what lies there.
 * Operations of MerLabCore take everything from the stack: push the window of {@code movavg} first.
 *
 * <p>Example: {@code {"token":"movavg"}}</p>
 *
 * @param token  operation token, as in {@code GET /operations}
 * @param params named options, only for + - * /: {@code {"alignment":"PAD_WITH_ZEROS"}} or a {@code variant} (E5.2)
 */
public record StackApplyDTO(
        @NotBlank @Size(max = 100) @Pattern(regexp = "\\S+") String token,
        Map<String, Object> params) {
}
