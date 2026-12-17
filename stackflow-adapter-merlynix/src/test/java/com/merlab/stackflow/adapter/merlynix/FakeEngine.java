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
package com.merlab.stackflow.adapter.merlynix;

import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerlynixEngine;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/** Calculates a few operations; the real ones are tested in the host. It remembers what it was asked. */
class FakeEngine implements MerlynixEngine {

    final List<String> asked = new ArrayList<>();
    final List<Call> modelCalls = new ArrayList<>();
    int untilStopped = Integer.MAX_VALUE;

    private static final Map<String, Integer> ARITY = Map.of("last", 1, "mean", 1, "movavg", 2, "abs", 1, "dup", 1,
            "fails", 1, "tools.twice", 1);

    @Override
    public OperationDescriptor operation(String word) {
        return ARITY.containsKey(word) ? new OperationDescriptor(word, word, "test", ARITY.get(word), null, null,
                OperationSource.MERLABCORE_RPN, false) : null;
    }

    @Override
    public List<StackElement> calculate(List<String> words, Map<String, StackElement> values) {
        asked.add(String.join(" ", words));
        Deque<StackElement> stack = new ArrayDeque<>();
        for (String word : words) {
            if (values.containsKey(word)) {
                stack.push(values.get(word));
                continue;
            }
            StackElement top = stack.pop();
            switch (word) {
                case "last" -> stack.push(StackElement.scalar(list(top).get(list(top).size() - 1)));
                case "mean" -> stack.push(StackElement.scalar(
                        list(top).stream().mapToDouble(Double::doubleValue).average().orElseThrow()));
                case "abs" -> stack.push(each(top, StackElement.scalar(0), (a, b) -> Math.abs(a)));
                case "tools.twice" -> stack.push(each(top, StackElement.scalar(2), (a, b) -> a * b));
                case "movavg" -> {
                    List<Double> signal = list(stack.pop());
                    int length = ((Number) top.value()).intValue();
                    stack.push(StackElement.signal(IntStream.range(0, signal.size()).mapToObj(i -> signal
                            .subList(Math.max(0, i - length + 1), i + 1).stream().mapToDouble(Double::doubleValue)
                            .average().orElseThrow()).toList()));
                }
                case "dup" -> {
                    stack.push(top);
                    stack.push(top);
                }
                case "fails" -> throw new NotFoundException("nothing found");
                case "+" -> stack.push(each(stack.pop(), top, Double::sum));
                case "-" -> stack.push(each(stack.pop(), top, (a, b) -> a - b));
                case "*" -> stack.push(each(stack.pop(), top, (a, b) -> a * b));
                case "/" -> stack.push(each(stack.pop(), top, (a, b) -> a / b));
                default -> throw new IllegalStateException(word);
            }
        }
        List<StackElement> result = new ArrayList<>(stack);
        java.util.Collections.reverse(result);
        return result;
    }

    @SuppressWarnings("unchecked") // signals only
    private static List<Double> list(StackElement element) {
        return (List<Double>) element.value();
    }

    private static StackElement each(StackElement a, StackElement b, java.util.function.DoubleBinaryOperator what) {
        if (a.value() instanceof Number left && b.value() instanceof Number right) {
            return StackElement.scalar(what.applyAsDouble(left.doubleValue(), right.doubleValue()));
        }
        int size = a.value() instanceof List<?> one ? one.size() : b.size();
        return StackElement.signal(IntStream.range(0, size).mapToObj(i -> what.applyAsDouble(at(a, i), at(b, i)))
                .toList());
    }

    private static double at(StackElement element, int i) {
        return element.value() instanceof Number number ? number.doubleValue() : list(element).get(i);
    }

    @Override
    public void checkModel(String model) {
        if (!model.equals("arima")) {
            throw new ValidationFailedException("no", List.of(new ErrorDetail("model", "there is no algorithm " + model)));
        }
    }

    @Override
    public void checkCalls(String model, List<Call> calls) {
        if (calls.stream().anyMatch(call -> call.action().equals("jump"))) {
            throw new ValidationFailedException("no", List.of(new ErrorDetail("model", "there is no action jump")));
        }
    }

    @Override
    public StackElement runModel(String model, List<Call> calls) {
        modelCalls.addAll(calls);
        return StackElement.vector(List.of(7.0, 8.0));
    }

    @Override
    public boolean isStopped() {
        return untilStopped-- <= 0;
    }
}
