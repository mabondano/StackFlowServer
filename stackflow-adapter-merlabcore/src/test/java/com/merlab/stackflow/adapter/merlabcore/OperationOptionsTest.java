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
import com.merlab.signals.experimental.rpn.PadOpAlternative;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Signals of different length, and the other classes of MerLabCore for the same operation (E5.2). */
class OperationOptionsTest {

    private static final StackElement LONG = StackElement.signal(List.of(1.0, 2.0, 3.0));
    private static final StackElement SHORT = StackElement.signal(List.of(10.0));

    private final MerLabCoreAdapter adapter = new MerLabCoreAdapter();

    private Object calculate(String token, Map<String, Object> options, StackElement second) {
        return adapter.applyRpn(token, List.of(LONG, second), options, MerLabCorePort.NOWHERE).get(0).value();
    }

    private ErrorDetail problem(String token, Map<String, Object> options) {
        return assertThrows(ValidationFailedException.class, () -> calculate(token, options, LONG)).details().get(0);
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            +, 11.0, 2.0
            -, -9.0, 2.0
            *, 10.0, 0.0
            """)
    void theShorterSignalIsFilledUpWithZeros(String token, double first, double second) {
        List<?> result = (List<?>) calculate(token, Map.of("alignment", "PAD_WITH_ZEROS"), SHORT);
        assertEquals(3, result.size());
        assertEquals(List.of(first, second), result.subList(0, 2));
        for (String strict : List.of("REQUIRE_EQUAL", "THROW_ERROR")) {
            assertThrows(ConflictException.class, () -> calculate(token, Map.of("alignment", strict), SHORT));
        }
        assertThrows(ConflictException.class, () -> calculate(token, Map.of(), SHORT), "only when asked");
    }

    @Test
    void theVariantsGiveTheSame() {
        assertEquals(calculate("+", Map.of(), LONG), calculate("+", Map.of("variant", "AddOpSimpleAlternative"), LONG));
        assertEquals(calculate("*", Map.of(), LONG),
                calculate("*", Map.of("variant", "MultiplyOpSignalOnlyAlternative"), LONG));
        assertEquals(List.of(11.0, 2.0, 3.0),
                calculate("+pwz", Map.of("variant", "AddPadWithZerosManualAlternative"), SHORT));
        assertEquals("*: does not work with SIGNAL, SCALAR", assertThrows(ConflictException.class, () -> calculate("*",
                Map.of("variant", "MultiplyOpSignalOnlyAlternative"), StackElement.scalar(2))).getMessage());
    }

    /** {@code PadOpAlternative} returns its signal; in an expression the word {@code pad} alone does the same. */
    @Test
    void padAloneChangesNothing() {
        Signal signal = new Signal(List.of(1.0, 2.0, 3.0));
        assertEquals(((Signal) new PadOpAlternative().apply(List.of(signal))).getValues(),
                adapter.evaluate(List.of("a", "pad"), List.of(), Map.of("a", LONG)).stack().get(0).value());
    }

    @Test
    void saysWhichOptionsThereAre() {
        assertEquals(new ErrorDetail("params", "mean has no options; it takes all its arguments from the stack"),
                assertThrows(ValidationFailedException.class, () -> adapter.applyRpn("mean", List.of(LONG),
                        Map.of("window", 3), MerLabCorePort.NOWHERE)).details().get(0));
        assertEquals("/ has no option window, only alignment", problem("/", Map.of("window", 3)).message());
        assertEquals("+ has no option pad, only alignment and variant", problem("+", Map.of("pad", true)).message());
        assertEquals(new ErrorDetail("params.alignment", "must be one of [REQUIRE_EQUAL, PAD_WITH_ZEROS, THROW_ERROR]"),
                problem("+", Map.of("alignment", "ZEROS")));
        assertEquals(new ErrorDetail("params.variant", "must be AddOpSimpleAlternative"),
                problem("+", Map.of("variant", "AddOp")));
        assertEquals("choose one: alignment or variant; a variant has no alignment",
                problem("+", Map.of("variant", "AddOpSimpleAlternative", "alignment", "THROW_ERROR")).message());
    }
}
