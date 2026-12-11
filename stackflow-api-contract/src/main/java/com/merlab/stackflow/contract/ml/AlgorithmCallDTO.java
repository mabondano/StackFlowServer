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
package com.merlab.stackflow.contract.ml;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

/**
 * A way to create an algorithm, or an action it can do; the lists have the names of the fields of
 * {@link AlgorithmRunDTO} and {@link AlgorithmActionDTO}.
 *
 * <p>Example: {@code {"name":"fit","data":[{"name":"inputs","type":"list of signals"}]}}</p>
 *
 * @param name          {@code new} for the usual way to create it, otherwise the value of {@code create} or of
 *                      {@code actions[].name}
 * @param params        what it needs to be created; only in {@code create}
 * @param data          what the action needs; only in {@code actions}
 * @param trainerParams what the class that trains it needs; only if it needs something
 */
public record AlgorithmCallDTO(
        @NotBlank String name,
        List<@Valid AlgorithmInputDTO> params,
        List<@Valid AlgorithmInputDTO> data,
        List<@Valid AlgorithmInputDTO> trainerParams) {
}
