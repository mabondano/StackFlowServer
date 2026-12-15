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
package com.merlab.stackflow.contract.usecase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

/**
 * An operation of the use case itself, an item of {@link MerLabUseCaseDTO#operations()}. The server stores it and does not
 * check that it exists; what it can do is decided in GSM9.
 *
 * <p>Example: {@code {"name":"Compare results","params":{"tolerance":0.001}}}</p>
 *
 * @param name   what it does, at most 150 characters
 * @param params named options; optional
 */
public record UseCaseOperationDTO(
        @NotBlank @Size(max = 150) String name,
        Map<String, Object> params) {
}
