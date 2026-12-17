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
package com.merlab.stackflow.contract.merlynix;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * A program of the language Merlynix ({@code /merlynix/programs}). Of a {@code POST} or {@code PUT} only {@code name},
 * {@code description} and {@code code} are read; the server finds out the rest.
 *
 * <p>Example: {@code {"name":"half","code":"pipeline half\\n  input: x\\n  output: x / 2\\nend"}}</p>
 *
 * @param id          only in answers
 * @param name        unique on the server: letters, digits and _, not beginning with a digit; its functions are the
 *                    operations {@code name.function}
 * @param description free text, at most 500 characters
 * @param code        the text of the program
 * @param inputs      what it takes from the stack, the last one from the top
 * @param params      what it takes from the configuration
 * @param outputs     how many values it leaves on the stack
 * @param functions   its functions
 * @param createdBy   user who may change it
 * @param createdAt   ISO-8601
 * @param updatedAt   ISO-8601
 */
public record MerlynixProgramDTO(
        Long id,
        @NotBlank @Pattern(regexp = NAME_PATTERN) String name,
        @Size(max = 500) String description,
        @NotBlank @Size(max = MAX_CODE) String code,
        List<String> inputs,
        List<Param> params,
        Integer outputs,
        List<Function> functions,
        Long createdBy,
        String createdAt,
        String updatedAt) {

    public static final String NAME_PATTERN = "[A-Za-z_][A-Za-z0-9_]{0,99}";

    public static final int MAX_CODE = 50_000;

    /** @param required whether the configuration must have it, because the program has no value of its own */
    public record Param(String name, boolean required) {
    }

    /** @param operation its name in an expression, such as {@code averages.smooth} */
    public record Function(String name, List<String> parameters, String operation) {
    }
}
