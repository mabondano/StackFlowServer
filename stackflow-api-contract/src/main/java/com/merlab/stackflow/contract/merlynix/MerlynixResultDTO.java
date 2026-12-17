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

import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;

/**
 * Answer of {@code POST /merlynix/run}.
 *
 * <p>Example: {@code {"outputs":[{"type":"SCALAR","value":2.5}],"alerts":[]}}</p>
 *
 * @param outputs what its line {@code output} gives, in that order
 * @param alerts  its lines {@code alert} whose condition was true; here they are only told, not saved
 * @param metrics numbers of the algorithms; only if there are any
 * @param saved   references of what it has saved; only if there is something
 */
public record MerlynixResultDTO(
        @NotNull List<@NotNull @Valid StackElementDTO> outputs,
        @NotNull List<@NotNull @Valid Alert> alerts,
        Map<String, Double> metrics,
        List<String> saved) {

    /** @param signal {@code BUY}, {@code SELL} or {@code REVIEW}; only a word, never an order */
    public record Alert(@NotBlank String program, @NotBlank @Pattern(regexp = "BUY|SELL|REVIEW") String signal,
            @NotBlank String message) {
    }
}
