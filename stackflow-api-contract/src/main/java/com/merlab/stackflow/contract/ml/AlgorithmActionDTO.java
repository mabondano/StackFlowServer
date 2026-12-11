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

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;

/**
 * One action of {@link AlgorithmRunDTO}: a method of the algorithm with its arguments.
 *
 * <p>Example: {@code {"name":"fit","data":{"inputs":[[1.0,2.0],[8.0,9.0]]}}}</p>
 *
 * @param name          name of the method, such as {@code fit}, {@code train} or {@code predict}
 * @param data          its arguments by name; optional
 * @param trainer       which class trains, if there are several; optional
 * @param trainerParams values of that class, if it needs any; optional
 * @param errorEvery    only for {@code train}: measure the error each time after so many epochs; optional
 */
public record AlgorithmActionDTO(
        @NotBlank String name,
        Map<String, Object> data,
        String trainer,
        Map<String, Object> trainerParams,
        @Min(1) Integer errorEvery) {
}
