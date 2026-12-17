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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Expressions and single operations with the real MerLabCore (E2.3), as the server runs them. */
class RpnCalculationTest {

    private static final Map<String, StackElement> VARIABLES = Map.of(
            "a", signal(1, 2, 4, 3, 5, 2, 1, 3),
            "b", signal(2, 1, 1, 2, 1, 4, 1, 2),
            "short", signal(1, 1),
            "w", StackElement.vector(List.of(0.25, 0.75)),
            "two", StackElement.scalar(2));

    private final MerLabCoreAdapter adapter = new MerLabCoreAdapter();

    private static StackElement signal(double... values) {
        return StackElement.signal(Arrays.stream(values).boxed().toList());
    }

    /** Splits at spaces; a text in quotes stays together. */
    private static List<String> tokens(String expression) {
        return Pattern.compile("'[^']*'|\\S+").matcher(expression).results().map(found -> found.group()).toList();
    }

    private RpnResult evaluate(String expression, StackElement... inputs) {
        return adapter.evaluate(tokens(expression), List.of(inputs), VARIABLES);
    }

    private StackElement top(String expression, StackElement... inputs) {
        List<StackElement> stack = evaluate(expression, inputs).stack();
        assertEquals(1, stack.size(), expression);
        return stack.get(0);
    }

    private String problem(String expression) {
        return assertThrows(ValidationFailedException.class, () -> evaluate(expression)).details().get(0).message();
    }

    @Test
    void anExpressionWithVariables() {
        assertEquals(signal(3, 3, 5, 5, 6, 6, 2, 5), top("a b +"));
        assertEquals(StackElement.scalar(4.375), top("a b + mean"));
        assertEquals(signal(2, 4, 8, 6, 10, 4, 2, 6), top("a two *"));
    }

    @Test
    void theInputsLieOnTheStackAtTheBeginning() {
        assertEquals(StackElement.scalar(2), top("mean", signal(1, 2, 3)));
        assertEquals(List.of(signal(1), signal(5)), evaluate("+", signal(1), signal(2), signal(3)).stack());
    }

    /** The shorter signal is filled up with zeros, but only for one addition. */
    /** DA-027 */
    @Test
    void dupAndSwapMoveWhatIsThere() {
        assertEquals(List.of(signal(1, 2), signal(1, 2)), evaluate("dup", signal(1, 2)).stack());
        assertEquals(List.of(signal(2), StackElement.scalar(3), signal(1)),
                evaluate("swap", signal(2), signal(1), StackElement.scalar(3)).stack());
        assertEquals(top("a 2 movavg a 4 movavg -"), top("a dup 2 movavg swap 4 movavg -"));
        assertTrue(problem("dup").endsWith("needs 1 element, the stack has 0"), problem("dup"));
        assertTrue(problem("a swap").endsWith("needs 2 elements, the stack has 1"));
        assertEquals(List.of(signal(2), signal(1)), adapter.applyRpn("swap", List.of(signal(1), signal(2))));
        assertThrows(ValidationFailedException.class,
                () -> adapter.applyRpn("dup", List.of(signal(1)), Map.of("variant", "x"), one -> ""));
    }

    @Test
    void theOtherWordsMoveToo() {
        StackElement three = StackElement.scalar(3);
        assertEquals(List.of(signal(1), signal(2), signal(1)), evaluate("over", signal(1), signal(2)).stack());
        assertEquals(List.of(signal(1)), evaluate("drop", signal(1), three).stack());
        assertEquals(List.of(signal(2), three, signal(1)), evaluate("rot", signal(1), signal(2), three).stack());
        assertEquals(List.of(signal(1), signal(2), three),
                evaluate("rot rot rot", signal(1), signal(2), three).stack(), "three times, all as before");
        assertTrue(problem("a a rot").endsWith("needs 3 elements, the stack has 2"));
    }

    @Test
    void smallCalculations() {
        assertEquals(signal(1, 2, 0), top("abs", signal(-1, 2, 0)));
        assertEquals(StackElement.scalar(5), top("-5 abs"));
        assertEquals(signal(2, 3, 0), top("sqrt", signal(4, 9, -1e-16)));
        assertTrue(problem("-4 sqrt").endsWith("there is no root of the negative number -4.0"));
        assertEquals(signal(5, 5, 5, 6), top("2 shift", signal(5, 6, 7, 8)));
        assertEquals(signal(0, 1, 2, 2), top("dup 2 shift -", signal(5, 6, 7, 8)), "what changed in two places");
        assertTrue(problem("a -1 shift").endsWith("needs a whole number from 0 to 7, not -1.0"));
        assertTrue(problem("a 8 shift").endsWith("not 8.0"));
        assertTrue(problem("a 1.5 shift").endsWith("not 1.5"));
        assertEquals(StackElement.scalar(8), top("last", signal(5, 8)));
        assertTrue(problem("2 last").endsWith("does not work with SCALAR"));
        assertTrue(problem("'x' abs").endsWith("does not work with TEXT"));
    }

    @Test
    void arithmeticTakesNumbers() {
        assertEquals(signal(2, 3), top("1 +", signal(1, 2)));
        assertEquals(signal(0, -1), top("1 swap -", signal(1, 2)));
        assertEquals(signal(2, 4), top("2 *", signal(1, 2)));
        assertEquals(StackElement.scalar(7), top("3 4 +"));
        assertEquals(signal(-1, 0, 1), top("dup mean -", signal(1, 2, 3)));
    }

    @Test
    void theLimitAlsoCountsCopies() {
        assertTrue(problem("500001 1 1 0 0 gsinall dup").contains("more than 1000000 values"));
    }

    @Test
    void padCountsForOneAddition() {
        assertEquals(signal(2, 3, 4, 3, 5, 2, 1, 3), top("pad a short +"));
        assertEquals(signal(2, 3, 4, 3, 5, 2, 1, 3), top("a pad short +"));
        assertThrows(ValidationFailedException.class, () -> evaluate("pad a short + short +"));
    }

    /** Operations that MerLabCore alone cannot run from a text (E1.3). */
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '~', textBlock = """
            a 2 false scale    | 2.0
            a 2 true scale     | 0.5
            a w wma            | 1.75
            'Raw' a plot       | 1.0
            8 1 1 0 false gsinall | 0.0
            8 1 1 0 true gsinall  | 50.0
            """)
    void helpedOperationsThatGiveASignal(String expression, double first) {
        assertEquals(first, ((List<?>) top(expression).value()).get(0), expression);
    }

    @Test
    void helpedOperationsThatGiveANumber() {
        assertEquals(ElementType.SCALAR, top("a 1 acor").type());
        assertEquals(ElementType.SCALAR, top("a 2.5 lqr").type());
        assertTrue(problem("a 1.5 acor").endsWith("needs a whole number, not 1.5"));
    }

    @Test
    void saveNeedsADatabase() {
        assertThrows(CapabilityNotSupportedException.class, () -> evaluate("a save"));
        assertThrows(CapabilityNotSupportedException.class, () -> adapter.applyRpn("save", List.of(signal(1))));
    }

    @Test
    void saveStoresTheSignalAndLeavesItOnTheStack() {
        List<StackElement> stored = new ArrayList<>();
        Function<StackElement, String> save = signal -> {
            stored.add(signal);
            return "signal:" + stored.size();
        };
        RpnResult result = adapter.evaluate(tokens("'Raw' a plot save 2 * save"), List.of(), VARIABLES, save);
        assertEquals(List.of("signal:1", "signal:2"), result.saved());
        assertEquals(List.of(VARIABLES.get("a").withMeta("title", "Raw"), signal(2, 4, 8, 6, 10, 4, 2, 6)), stored);
        assertEquals(List.of(stored.get(1).withMeta("ref", "signal:2")), result.stack());
        assertEquals("save: does not work with SCALAR", assertThrows(ConflictException.class,
                () -> adapter.applyRpn("save", List.of(StackElement.scalar(1)), Map.of(), save)).getMessage());
    }

    /** MerLabCore would print the error and go on as if the signal were stored (ACOMODO_MERLABCORE P5). */
    @Test
    void aProblemOfTheDatabaseIsNotHidden() {
        IllegalStateException down = new IllegalStateException("no connection");
        Function<StackElement, String> save = signal -> {
            throw down;
        };
        assertSame(down, assertThrows(IllegalStateException.class,
                () -> adapter.evaluate(List.of("a", "save"), List.of(), VARIABLES, save)));
        assertSame(down, assertThrows(IllegalStateException.class,
                () -> adapter.applyRpn("save", List.of(signal(1)), Map.of(), save)));
    }

    /** DA-010: the values and the title, no window. The signal stays on the stack, as in MerLabCore. */
    @Test
    void plotGivesTheSignalWithItsTitle() {
        RpnResult one = evaluate("'Raw signal' a plot");
        assertEquals(List.of(VARIABLES.get("a").withMeta("title", "Raw signal")), one.stack());
        assertEquals(one.stack(), one.plots());

        RpnResult used = evaluate("'Raw signal' a plot mean");
        assertEquals(List.of(StackElement.scalar(2.625)), used.stack());
        assertEquals(one.plots(), used.plots(), "also when the calculation goes on");
    }

    @Test
    void fftGivesComplexNumbers() {
        StackElement spectrum = top("fft", signal(1, 0, 0, 0));
        assertEquals(ElementType.COMPLEX_VECTOR, spectrum.type());
        assertEquals(List.of(1.0, 0.0), ((List<?>) spectrum.value()).get(0));
    }

    /** Every operation runs as its own example says: what {@code GET /operations} will show must be true. */
    @Test
    void everyExampleRuns() {
        Map<String, StackElement> names = new HashMap<>();
        for (String signal : List.of("sig1", "sig2", "sigA", "sigB", "signal", "kernel", "sigMain", "sigKernel")) {
            names.put(signal, VARIABLES.get("a"));
        }
        names.put("weights", VARIABLES.get("w"));
        for (String one : List.of("factor", "stride", "alpha", "alphaL", "alphaH", "window", "sigma", "amplitude", "freq",
                "phase", "normalize", "cutoff", "low", "high", "weight")) {
            names.put(one, StackElement.scalar(1));
        }
        names.put("size", StackElement.scalar(8));
        List<String> failed = new ArrayList<>();
        for (OperationDescriptor operation : adapter.listRpnOperations()) {
            String example = operation.example().replace('"', '\'');
            try {
                assertEquals("drop".equals(operation.token()),
                        adapter.evaluate(tokens(example), List.of(), names).stack().isEmpty());
            } catch (CapabilityNotSupportedException ex) {
                assertEquals("save", operation.token());
            } catch (ValidationFailedException ex) {
                failed.add(example + " -> " + ex.details().get(0).message());
            }
        }
        assertEquals(List.of(), failed);
    }

    @Test
    void theMessageNamesTheToken() {
        assertEquals("Token 2, nrom is no operation, variable or number", problem("a nrom"));
        assertEquals("Token 2, +: needs 2 elements, the stack has 1", problem("a +"));
        assertEquals("Token 3, +: does not work with SCALAR, TEXT", problem("two 'x' +"));
    }

    /** MerLabCore alone would say "Illegal Capacity: -1" or "Index -1 out of bounds for length 0". */
    @Test
    void anEmptySignalGivesAClearMessage() {
        String reason = "a signal is empty or a number is too small or too large";
        StackElement empty = signal();
        StackElement two = VARIABLES.get("two");
        for (Map.Entry<String, List<StackElement>> call : Map.of("ip", List.of(empty, two), "conv", List.of(empty, empty),
                "convR", List.of(empty, empty), "gsmooth", List.of(empty, StackElement.scalar(1e9))).entrySet()) {
            assertEquals(call.getKey() + ": " + reason, assertThrows(ConflictException.class,
                    () -> adapter.applyRpn(call.getKey(), call.getValue())).getMessage());
        }
        assertEquals("Token 6, gsinall: " + reason, problem("-1 1 1 0 0 gsinall"));
    }

    @Test
    void aNumberCannotFillTheMemory() {
        assertTrue(problem("2000000000 1 1 0 0 gsinall").contains("more than 1000000 values"));
        assertTrue(problem("2000000000 0 1 gnormall").contains("more than 1000000 values"));
        assertTrue(problem("a 1000000 ip").contains("more than 1000000 values"));
        assertEquals("Token 12, gnormall: more than 1000000 values at the same time",
                problem("400000 0 1 gnormall 400000 0 1 gnormall 400000 0 1 gnormall"));
        assertTrue(problem("'Big' 600000 0 1 gnormall plot mean").contains("at the same time"), "a plot stays too");
        assertEquals(1, evaluate("600000 0 1 gnormall mean 600000 0 1 gnormall mean gsin").stack().size() - 2);
    }

    @Test
    void anOperationCannotCalculateForHours() {
        assertEquals("Token 9, conv: too much to calculate: 400000 x 400000 values",
                problem("400000 0 1 gnormall 400000 0 1 gnormall conv"));
        assertTrue(problem("400000 0 1 gnormall 400000 movavg").contains("too much to calculate"));
    }

    /** A single operation leaves what lies below untouched: the same object, with its meta. */
    @Test
    void applyTouchesOnlyItsArguments() {
        StackElement below = signal(1, 2).withMeta("unit", "V");
        List<StackElement> stack = adapter.applyRpn("mean", List.of(below, signal(1, 2, 3)));
        assertSame(below, stack.get(0));
        assertEquals(StackElement.scalar(2), stack.get(1));
    }

    @Test
    void applyRefusesWhatDoesNotFit() {
        assertThrows(ValidationFailedException.class, () -> adapter.applyRpn("nrom", List.of(signal(1))));
        assertEquals("+: needs 2 elements, the stack has 1",
                assertThrows(ConflictException.class, () -> adapter.applyRpn("+", List.of(signal(1)))).getMessage());
        assertEquals("norm: does not work with SCALAR",
                assertThrows(ConflictException.class, () -> adapter.applyRpn("norm", List.of(StackElement.scalar(1))))
                        .getMessage());
    }

    /** {@code +} prints in MerLabCore; on the server nothing of it may appear, but everything else does. */
    @Test
    void theConsoleStaysQuiet() {
        PrintStream before = System.out;
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        System.setOut(new PrintStream(printed, true));
        try {
            evaluate("a b +");
            System.out.print("visible");
            assertEquals("visible", printed.toString());
            QuietConsole.uninstall();
            System.out.print(" again");
            assertEquals("visible again", printed.toString());
        } finally {
            System.setOut(before);
        }
    }
}
