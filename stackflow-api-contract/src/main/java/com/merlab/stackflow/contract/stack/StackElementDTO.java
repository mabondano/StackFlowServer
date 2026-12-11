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
import java.util.Map;

/**
 * One element of an RPN stack as it travels over REST (DISENO_REVISION_2 §5, {@code StackElement}).
 *
 * <p>An element carries <b>either</b> a reference to stored data <b>or</b> an inline value, never both and
 * never neither ({@link RefXorValue}):</p>
 * <ul>
 *   <li>{@code ref}: {@code signal:12}, {@code dataset:3}, {@code file:7} or {@code model:5}; the server loads
 *       the data itself, so large signals never travel in the request;</li>
 *   <li>{@code value}: inline data for small things: a number ({@code SCALAR}), a list of numbers
 *       ({@code VECTOR}, {@code SIGNAL}), a list of {@code [re, im]} pairs ({@code COMPLEX_VECTOR}) a string ({@code TEXT})
 *       or {@code {"inputs":[[…]],"targets":[[…]]}} ({@code DATASET});
 *       at most {@value #MAX_INLINE_VALUES} list entries.</li>
 * </ul>
 *
 * <p>Examples: {@code {"type":"SIGNAL","ref":"signal:12"}}, {@code {"type":"SCALAR","value":8000}},
 * {@code {"type":"VECTOR","value":[1.0,2.5,3.0],"meta":{"unit":"V"}}}</p>
 *
 * @param type  {@code SCALAR}, {@code VECTOR}, {@code COMPLEX_VECTOR}, {@code SIGNAL}, {@code DATASET},
 *              {@code IMAGE}, {@code TEXT} or {@code MODEL_REF}
 * @param ref   reference to stored data, {@code kind:id}
 * @param value inline value
 * @param meta  extra information (unit, sample rate, column names…); optional
 */
@RefXorValue
public record StackElementDTO(
        @NotBlank @Pattern(regexp = TYPE_PATTERN) String type,
        @Pattern(regexp = REF_PATTERN) String ref,
        Object value,
        Map<String, Object> meta) {

    /** Regular expression that accepts exactly one element type. */
    public static final String TYPE_PATTERN = "SCALAR|VECTOR|COMPLEX_VECTOR|SIGNAL|DATASET|IMAGE|TEXT|MODEL_REF";

    /** Shape of a reference: a kind and a positive id, e.g. {@code signal:12}. */
    public static final String REF_PATTERN = "(signal|dataset|file|model):[1-9][0-9]{0,18}";

    /** Largest inline list ({@code VECTOR} or {@code COMPLEX_VECTOR}); bigger data goes by {@code ref}. */
    public static final int MAX_INLINE_VALUES = 10_000;

    /** An element that points to stored data. */
    public static StackElementDTO ofRef(String type, String ref) {
        return new StackElementDTO(type, ref, null, null);
    }

    /** An element with an inline value. */
    public static StackElementDTO ofValue(String type, Object value) {
        return new StackElementDTO(type, null, value, null);
    }
}
