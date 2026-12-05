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

import com.merlab.stackflow.contract.stack.StackElementDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Response of {@code POST /operations/{token}/execute}: what the operation left on the stack.
 *
 * <p>{@code outputs} are bottom first, like the inputs. Small results come inline ({@code value}); large
 * ones (e.g. a filtered signal) are stored by the server and come back as a {@code ref}, so they follow the
 * same rules as any {@link StackElementDTO}.</p>
 *
 * <p>Example: {@code {"outputs":[{"type":"SIGNAL","ref":"signal:31"}]}}</p>
 *
 * @param outputs resulting stack elements, bottom first; empty if the operation leaves nothing
 */
public record OperationResultDTO(
        @NotNull List<@NotNull @Valid StackElementDTO> outputs) {
}
