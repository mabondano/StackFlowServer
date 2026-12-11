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
package com.merlab.stackflow.domain.stack;

/** Kind of a {@link StackElement} (DISENO_REVISION_3 §5). The names are the ones the REST API uses. */
public enum ElementType {

    /** One number. */
    SCALAR,
    /** A list of numbers without a meaning of its own, for example weights. */
    VECTOR,
    /** A list of complex numbers, for example the result of {@code fft}. */
    COMPLEX_VECTOR,
    /** Samples of a signal, in order. */
    SIGNAL,
    /** Rows with inputs and targets, for learning. */
    DATASET,
    /** An image, for example the chart of {@code plot}. */
    IMAGE,
    /** Text. */
    TEXT,
    /** A stored model; always by reference. */
    MODEL_REF
}
