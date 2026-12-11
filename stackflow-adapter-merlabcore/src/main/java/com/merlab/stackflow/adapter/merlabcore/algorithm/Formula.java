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
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A function written in RPN (DA-012, point 4): {@code x} is the whole list that it receives; {@code x0}, {@code x1} and so
 * on are its numbers.
 */
final class Formula {

    static final String NUMBER = "formula in RPN that gives a number, with x (the list) or x0, x1, ... (its numbers)";
    static final String LIST = "formula in RPN that gives a list, with x (the list) or x0, x1, ... (its numbers)";

    private final RpnFormulas rpn;
    private final List<String> tokens;
    private final String at;

    Formula(RpnFormulas rpn, String text, String at) {
        this.rpn = rpn;
        this.at = at;
        if (text.isBlank()) {
            throw new InputProblem(at, "must not be empty");
        }
        tokens = List.of(text.trim().split("\\s+"));
        Map<String, StackElement> any = new HashMap<>(); // how many numbers there are is only known later
        tokens.stream().filter(token -> token.matches("x\\d{0,6}")).forEach(token -> any.put(token, StackElement.scalar(1)));
        String problem = rpn.problem(tokens, any);
        if (problem != null) {
            throw new InputProblem(at, problem);
        }
    }

    double number(double[] x) {
        List<StackElement> stack = calculate(x);
        if (stack.size() != 1 || !(stack.get(0).value() instanceof Number number)) {
            throw failed("must leave one number on the stack, it leaves " + left(stack));
        }
        return number.doubleValue();
    }

    /** One signal, or the numbers of the list one after the other. */
    double[] list(double[] x) {
        List<StackElement> stack = calculate(x);
        List<?> values = stack.size() == 1 && stack.get(0).value() instanceof List<?> signal ? signal
                : stack.stream().map(StackElement::value).toList();
        if (values.isEmpty() || !values.stream().allMatch(Number.class::isInstance)) {
            throw failed("must leave a signal or numbers on the stack, it leaves " + left(stack));
        }
        return values.stream().mapToDouble(value -> ((Number) value).doubleValue()).toArray();
    }

    private List<StackElement> calculate(double[] x) {
        Map<String, StackElement> variables = new HashMap<>();
        variables.put("x", StackElement.signal(Arrays.stream(x).boxed().toList()));
        for (int i = 0; i < x.length; i++) {
            if (tokens.contains("x" + i)) {
                variables.put("x" + i, StackElement.scalar(x[i]));
            }
        }
        try {
            return rpn.calculate(tokens, variables);
        } catch (IllegalArgumentException e) {
            throw failed(e.getMessage());
        }
    }

    private UnprocessableResultException failed(String reason) {
        return new UnprocessableResultException(at + ": " + reason, null);
    }

    private static String left(List<StackElement> stack) {
        return stack.isEmpty() ? "nothing" : stack.stream().map(one -> one.type().name()).toList().toString();
    }
}
