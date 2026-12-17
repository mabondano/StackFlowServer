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

import com.merlab.signals.core.Signal;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.operation.OperationSource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Function;

/**
 * Operations of the stack that MerLabCore does not have (DA-027): words that move elements, as on an RPN calculator, and
 * four small calculations for indicators.
 */
final class StackWords {

    /** A variance such as {@code mean(x * x) - mean(x) * mean(x)} may be a little below 0, because numbers are rounded. */
    private static final double ROUNDING = -1e-12;

    private static final String STACK = "Stack";
    private static final String TRANSFORM = "Transform";

    private static final Map<String, Word> WORDS = new LinkedHashMap<>();

    static {
        add("dup", 1, STACK, "Copies the element on top of the stack, to use it twice.", "sig1 dup",
                in -> List.of(in.get(0), in.get(0)));
        add("swap", 2, STACK, "Changes the order of the top two elements of the stack.", "sig1 sig2 swap",
                in -> List.of(in.get(1), in.get(0)));
        add("over", 2, STACK, "Copies the second element of the stack to the top.", "sig1 sig2 over",
                in -> List.of(in.get(0), in.get(1), in.get(0)));
        add("drop", 1, STACK, "Removes the element on top of the stack.", "sig1 drop", in -> List.of());
        add("rot", 3, STACK, "Brings the third element of the stack to the top.", "sig1 sig2 1 rot",
                in -> List.of(in.get(1), in.get(2), in.get(0)));
        add("abs", 1, TRANSFORM, "Removes the sign of every value.", "sig1 abs", in -> List.of(each(in.get(0), Math::abs)));
        add("sqrt", 1, TRANSFORM, "Square root of every value.", "sig1 sqrt",
                in -> List.of(each(in.get(0), StackWords::root)));
        add("shift", 2, TRANSFORM, "Moves the values later by some places, such as the price 10 candles ago. The length "
                + "stays; the first places repeat the first value.", "sig1 2 shift",
                in -> List.of(shift(in.get(0), in.get(1))));
        add("last", 1, TRANSFORM, "The last value of a signal, as a number.", "sig1 last", in -> List.of(last(in.get(0))));
    }

    /**
     * @param arity       how many elements it takes
     * @param calculation from the elements it takes to those it leaves, the top one last
     */
    record Word(int arity, OperationDescriptor descriptor, Function<List<Object>, List<Object>> calculation) {
    }

    private StackWords() {
    }

    private static void add(String token, int arity, String category, String description, String example,
            Function<List<Object>, List<Object>> calculation) {
        WORDS.put(token, new Word(arity, new OperationDescriptor(token, token, category, arity, description, example,
                OperationSource.STACK, false), calculation));
    }

    /** {@code null} if there is no such word. */
    static Word find(String token) {
        return WORDS.get(token);
    }

    static List<OperationDescriptor> descriptors() {
        return WORDS.values().stream().map(Word::descriptor).toList();
    }

    private static Object each(Object value, DoubleUnaryOperator change) {
        if (value instanceof Number number) {
            return change.applyAsDouble(number.doubleValue());
        }
        return new Signal(signal(value).getValues().stream().map(change::applyAsDouble).toList());
    }

    private static double root(double value) {
        if (value < ROUNDING) {
            throw new IllegalArgumentException("there is no root of the negative number " + value);
        }
        return Math.sqrt(Math.max(0, value));
    }

    /** Only to the past: a value from the future would make every test of an indicator look too good. */
    private static Signal shift(Object value, Object count) {
        Signal signal = signal(value);
        double places = ((Number) count).doubleValue();
        if (places != Math.rint(places) || places < 0 || places >= signal.size()) {
            throw new IllegalArgumentException("needs a whole number from 0 to " + (signal.size() - 1) + ", not " + places);
        }
        List<Double> values = signal.getValues();
        List<Double> later = new ArrayList<>(values.size());
        later.addAll(Collections.nCopies((int) places, values.get(0)));
        later.addAll(values.subList(0, values.size() - (int) places));
        return new Signal(later);
    }

    private static Object last(Object value) {
        return signal(value).getValues().get(signal(value).size() - 1);
    }

    private static Signal signal(Object value) {
        Signal signal = (Signal) value;
        if (signal.size() == 0) {
            throw new IllegalArgumentException("the signal is empty");
        }
        return signal;
    }
}
