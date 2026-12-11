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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.merlab.signals.core.Signal;
import com.merlab.signals.rpn.RPNEngine;
import com.merlab.signals.rpn.RPNOperation;
import com.merlab.signals.rpn.RPNOperationProfiles;
import com.merlab.signals.rpn.RPNParser;
import com.merlab.signals.rpn.RPNStack;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Inventory of the RPN engine of MerLabCore, as it is (E1.3): which of its 41 operations run from a text expression,
 * and why the other six need help from the adapter (E2.3). If a new MerLabCore changes this, the test says so.
 */
class RpnInventoryTest {

    /** Cannot run from text: they need an Integer, a Boolean, an array, a text or a database on the stack. */
    private static final Set<String> NEED_HELP = Set.of("scale", "acor", "wma", "lqr", "plot", "save");

    private static final Map<String, Signal> VARIABLES = Map.of(
            "a", signal(1, 2, 4, 3, 5, 2, 1, 3),
            "b", signal(2, 1, 1, 2, 1, 4, 1, 2),
            "short", signal(1, 1),
            "k", signal(0.5, 0.5));

    /** 35 operations: expression and first value of the result (or the number itself). */
    @ParameterizedTest
    @CsvSource(textBlock = """
            a b +,            3.0
            a short +pwz,     2.0
            a b -,           -1.0
            a b *,            2.0
            a b /,            0.5
            a norm,           0.0
            a 2 dec,          1.0
            a 2 ip,           1.0
            a deriv,          1.0
            a intg,           1.0
            a k conv,         0.5
            a k convR,        0.5
            a k 2 convRS,     0.5
            a 0.5 lpf,        1.0
            a 0.5 hpf,        1.0
            a 0.5 0.5 bpf,    1.0
            a mean,           2.625
            a var,            1.734375
            a std,            1.3169567191065923
            a median,         2.5
            a min,            1.0
            a max,            5.0
            a range,          4.0
            a 3 movavg,       1.0
            a 1 gsmooth,      3.6
            a zcr,            0.0
            a skew,           0.385
            a kurt,           2.065
            a b 0.5 blend,    1.5
            a 2 4 clamp,      2.0
            8 1 0.2 0 0 gsinall, 0.0
            gsin,             50.0
            gnorm,            0.228
            8 0 1 gnormall,   1.14
            """)
    void runsFromText(String expression, double first) {
        Object result = evaluate(expression);
        double value = result instanceof Signal signal ? signal.get(0) : (Double) result;
        assertEquals(first, value, 0.02, expression);
    }

    /** {@code fft} leaves a list of complex numbers, not a Signal, and needs 2, 4, 8, 16… samples. */
    @Test
    void fftNeedsAPowerOfTwo() {
        assertEquals(8, ((List<?>) evaluate("a fft")).size());
        assertThrows(IllegalArgumentException.class, () -> evaluate("8 1 0.2 0 0 gsinall deriv fft"));
    }

    @Test
    void theInventoryIsComplete() {
        Set<String> tokens = engine().listOperations().stream().map(RPNOperation::getName)
                .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(41, tokens.size());

        Set<String> checked = new TreeSet<>(NEED_HELP);
        Stream.of("+ +pwz - * / norm dec ip deriv intg conv convR convRS lpf hpf bpf fft mean var std median min max"
                + " range movavg gsmooth zcr skew kurt blend clamp gsinall gsin gnorm gnormall").flatMap(
                        line -> Stream.of(line.split(" "))).forEach(checked::add);
        assertEquals(checked, tokens);
    }

    /** The token is also the name of the operation, so the list of operations is enough to find the tokens. */
    @Test
    void theNameIsTheToken() {
        RPNEngine engine = engine();
        engine.listOperations().forEach(op -> assertEquals(op, engine.findOperationByName(op.getName())));
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            a 2 false scale
            a 1 acor
            a k wma
            a 1 lqr
            title a plot
            db a save
            """)
    void theOthersDoNotRunFromText(String expression) {
        assertThrows(RuntimeException.class, () -> evaluate(expression));
    }

    /** {@code lqr} says it takes one argument and reads two: the engine of MerLabCore alone can never run it. */
    @Test
    void lqrDeclaresOneArgumentAndReadsTwo() {
        RPNOperation lqr = engine().findOperationByName("lqr");
        assertEquals(1, lqr.arity());
        assertThrows(IndexOutOfBoundsException.class, () -> lqr.apply(List.of(List.of(1.0, 2.0))));
    }

    private static RPNEngine engine() {
        RPNEngine engine = new RPNEngine();
        RPNOperationProfiles.registerGeneral(engine);
        return engine;
    }

    private static Object evaluate(String expression) {
        RPNStack stack = new RPNStack();
        new RPNParser().parseAndExecute(expression, VARIABLES, stack);
        assertEquals(1, stack.size(), expression);
        return stack.peek();
    }

    private static Signal signal(double... values) {
        return new Signal(java.util.Arrays.stream(values).boxed().toList());
    }
}
