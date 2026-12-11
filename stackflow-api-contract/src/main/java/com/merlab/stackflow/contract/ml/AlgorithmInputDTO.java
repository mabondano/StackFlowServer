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

import jakarta.validation.constraints.NotBlank;

/**
 * One value that an algorithm asks for. Example: {@code {"name":"inputs","type":"list of signals"}}
 *
 * @param name its name in the request
 * @param type how to write it
 */
public record AlgorithmInputDTO(@NotBlank String name, @NotBlank String type) {
}
