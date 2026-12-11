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
package com.merlab.stackflow.adapter.merlabcore.algorithm;

import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/** Calculates with the RPN engine of MerLabCore, for the algorithms that ask for a function (DA-012, point 4). */
public interface RpnFormulas {

    /** @return what is wrong with the tokens before anything is calculated; {@code null} if nothing is */
    String problem(List<String> tokens, Map<String, StackElement> variables);

    /**
     * @return the stack at the end, bottom first
     * @throws IllegalArgumentException if a token cannot be done; the message names it
     */
    List<StackElement> calculate(List<String> tokens, Map<String, StackElement> variables);
}
