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
package com.merlab.stackflow.adapter.merlabcore;

import com.merlab.stackflow.adapter.merlabcore.algorithm.RpnFormulas;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/** The formulas of the algorithms use the same RPN as the stack. */
final class ServerFormulas implements RpnFormulas {

    @Override
    public String problem(List<String> tokens, Map<String, StackElement> variables) {
        try {
            calculation().check(tokens, variables);
            return tokens.contains("save") ? "cannot save: it is calculated many times" : null;
        } catch (RpnCalculation.Problem e) {
            return e.getMessage();
        }
    }

    @Override
    public List<StackElement> calculate(List<String> tokens, Map<String, StackElement> variables) {
        RpnCalculation calculation = calculation();
        try {
            calculation.run(tokens, variables);
        } catch (RpnCalculation.Problem e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
        return calculation.result().stack();
    }

    private static RpnCalculation calculation() {
        return new RpnCalculation(List.of(), element -> {
            throw new IllegalStateException("a formula cannot save");
        }).withNumbers();
    }
}
