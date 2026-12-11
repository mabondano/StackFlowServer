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
import java.util.List;

/**
 * What one action gave back. Example: {@code {"name":"predict","value":[0.9651]}}
 *
 * @param name   the action
 * @param value  a number, a text, a list or an object; missing if it gave nothing back
 * @param errors the error curve: mean squared error after each part of the training; only with {@code errorEvery}
 */
public record AlgorithmActionResultDTO(@NotBlank String name, Object value, List<Double> errors) {
}
