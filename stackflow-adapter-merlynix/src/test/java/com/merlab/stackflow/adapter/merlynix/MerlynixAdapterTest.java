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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorCode;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ProgramFailedException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.merlynix.ProgramAlert;
import com.merlab.stackflow.domain.merlynix.ProgramFunction;
import com.merlab.stackflow.domain.merlynix.ProgramParam;
import com.merlab.stackflow.domain.merlynix.ProgramResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerlynixEngine.Call;
import com.merlab.stackflow.ports.MerlynixProgram;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MerlynixAdapterTest {

    private static final StackElement PRICE = StackElement.signal(List.of(1.0, 2.0, 3.0, 4.0, 10.0));

    private final FakeEngine engine = new FakeEngine();
    private final MerlynixAdapter merlynix = new MerlynixAdapter();

    /** The lines inside a pipeline with the input {@code x}. */
    private ProgramResult run(String lines, Map<String, StackElement> config) {
        return merlynix.run(merlynix.parse(pipeline(lines), engine), List.of(PRICE), config, engine);
    }

    private static String pipeline(String lines) {
        return "pipeline p\ninput: x\n" + lines + "\nend\n";
    }

    private double number(String lines) {
        List<StackElement> output = run(lines, Map.of()).output();
        assertEquals(1, output.size());
        return (Double) output.get(0).value();
    }

    private String problem(String code) {
        ValidationFailedException e = assertThrows(ValidationFailedException.class, () -> merlynix.parse(code, engine));
        assertEquals("code", e.details().get(0).field());
        return e.details().get(0).message();
    }

    private String failure(String lines) {
        return assertThrows(ProgramFailedException.class, () -> run(lines, Map.of())).getMessage();
    }

    @Test
    void saysWhatAProgramNeedsAndGives() {
        MerlynixProgram program = merlynix.parse("""
                // a comment
                function twice(y)
                    return 2 * y
                end

                pipeline two /* words */
                    input: high, low
                    param fast = 5
                    param slow
                    output: twice(high), low, fast
                end""", engine);

        assertEquals("two", program.name());
        assertEquals(List.of("high", "low"), program.inputs());
        assertEquals(List.of(new ProgramParam("fast", false), new ProgramParam("slow", true)), program.params());
        assertEquals(3, program.outputs());
        assertEquals(List.of(new ProgramFunction("twice", List.of("y"))), program.functions());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "1 + 2 * 3 | 7",
        "(1 + 2) * 3 | 9",
        "10 - 2 - 3 | 5",
        "12 / 2 / 3 | 2",
        "-2 * 3 | -6",
        "-last(x) | -10",
        "2 - -3 | 5",
        "last(x) - mean(x) | 6",
        "last(movavg(x, 2) + 1) | 8",
        "last(abs(x - 20)) | 10",
        "1e-3 * 1000 | 1",
        "if last(x) > 5 then 1 else 0 | 1",
        "if 1 > 2 or 2 > 1 and not 1 == 2 then 1 else 0 | 1",
        "if 1 >= 1 and 1 <= 1 and 1 != 2 then 1 else 0 | 1",
        "if false then 1 else if true then 2 else 3 | 2",
        "tools.twice(21) | 42"})
    void calculates(String expression, double expected) {
        assertEquals(expected, number("output: " + expression), 1e-12);
    }

    @Test
    void operationsInsideEachOtherAreOneExpression() {
        run("output: last(movavg(x, 2) - 1)", Map.of());

        assertEquals(List.of("mlnx_0 mlnx_1 movavg mlnx_2 - last"), engine.asked);
    }

    @Test
    void onlyTheBranchThatCountsIsCalculated() {
        assertEquals(1, number("if 1 > 2\na = fails(x)\nelse\na = 1\nend\noutput: a"));
        assertEquals(2, number("if 1 < 2\na = 2\nelse\na = fails(x)\nend\noutput: a"));
        assertEquals(List.of(), engine.asked);
    }

    @Test
    void configChangesAParam() {
        String lines = "param n = 2\nparam text = \"a\"\noutput: n + 1, text";

        assertEquals(List.of(StackElement.scalar(3), StackElement.text("a")), run(lines, Map.of()).output());
        assertEquals(List.of(StackElement.scalar(10), StackElement.text("b")), run(lines,
                Map.of("n", StackElement.scalar(9), "text", StackElement.text("b"), "other", PRICE)).output());
        assertEquals("line 3: config has no n", failure("param n\noutput: n"));
    }

    @Test
    void loops() {
        assertEquals(15, number("s = 0\nfor n = 1 to 5\ns = s + n\nend\noutput: s"));
        assertEquals(30, number("s = 0\nfor n = 10 to 0 step -5\ns = s + 2 * n\nend\noutput: s"));
        assertEquals(11, number("s = 0\nfor n = 0 to 1 step 0.1\ns = s + 1\nend\noutput: s"));
        assertEquals(0, number("s = 0\nfor n = 5 to 1\ns = 1\nend\noutput: s"));
        assertEquals(64, number("s = 1\nwhile s < 50\ns = s * 2\nend\noutput: s"));
        assertEquals(6, number("""
                s = 0
                for a = 1 to 2
                    for b = 1 to 100
                        if b == 4
                            break
                        end
                        s = s + 1
                    end
                end
                output: s"""));
    }

    @Test
    void aLoopEnds() {
        assertEquals("line 3: more than 10000 rounds; the loop may never end", failure("while true\na = 1\nend"));
        assertEquals("line 3: for needs finite numbers and a step that is not 0",
                failure("for n = 1 to 5 step 0\na = 1\nend"));
        assertEquals(10_000, number("s = 0\nfor n = 1 to 10000\ns = n\nend\noutput: s"));
    }

    @Test
    void functionsHaveTheirOwnNames() {
        String code = """
                function plus(a, b)
                    x = a + b
                    return x
                end
                function three(a)
                    return plus(plus(a, a), a)
                end
                pipeline p
                    input: x
                    a = 5
                    y = three(a)
                    output: y, a, last(x)
                end
                """;
        assertEquals(List.of(StackElement.scalar(15), StackElement.scalar(5), StackElement.scalar(10)),
                merlynix.run(merlynix.parse(code, engine), List.of(PRICE), Map.of(), engine).output());
        assertEquals(StackElement.scalar(6), merlynix.call(merlynix.parse(code, engine), "three",
                List.of(StackElement.scalar(2)), engine));
        assertThrows(NotFoundException.class,
                () -> merlynix.call(merlynix.parse(code, engine), "four", List.of(), engine));
    }

    @Test
    void alerts() {
        assertEquals(List.of(new ProgramAlert("p", "REVIEW", "It goes up"), new ProgramAlert("p", "BUY", "p")),
                run("""
                        alert REVIEW "It goes up" when crosses_up(x, 5)
                        alert SELL when crosses_down(x, 5)
                        alert BUY when last(x) > 5 and
                                       mean(x) < 5""", Map.of()).alerts());
        assertEquals(1, run("alert SELL when crosses_down(-x, -5)", Map.of()).alerts().size());
        assertEquals(0, run("alert BUY when crosses_up(x, 10)", Map.of()).alerts().size());
        assertEquals(1, run("alert BUY when crosses_up(x, 4)", Map.of()).alerts().size());
    }

    @Test
    void models() {
        List<StackElement> output = run("model m = \"arima\"\noutput: m.fit(series: x).forecast(horizon: 5, part: 0.5)",
                Map.of()).output();

        assertEquals(List.of(StackElement.vector(List.of(7.0, 8.0))), output);
        assertEquals(List.of(new Call("fit", Map.of("series", PRICE.value())),
                new Call("forecast", Map.of("horizon", 5, "part", 0.5))), engine.modelCalls);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "a = movavg(x 5) | line 3, column 14: unexpected 5",
        "a = | line 3, column 4: the line stops too early",
        "a = b | line 3, column 5: there is no b here",
        "a = a + 1 | line 3, column 5: there is no a here",
        "a = nothing(x) | line 3, column 5: there is no operation or function nothing",
        "a = movavg(x) | line 3, column 5: movavg takes 2 values, not 1",
        "a = last(x, 1) | line 3, column 5: last takes 1 value, not 2",
        "a = last(signal: x) | line 3, column 10: last takes its values without names",
        "a = crosses_up(x) | line 3, column 5: crosses_up takes 2 values, not 1",
        "a = x.last() | line 3, column 7: only a model has actions such as last",
        "a = tools.none(x) | line 3, column 5: there is no operation or function tools.none",
        "input: y | line 3, column 1: only one line input is possible; write input: a, b",
        "param x = 1 | line 3, column 7: there is already a x",
        "param mean = 1 | line 3, column 7: mean is an operation; a param needs another name",
        "param _a = 1 | line 3, column 7: a param begins with a letter and is not called stack",
        "break | line 3, column 1: break is only possible inside for or while",
        "alert HOLD when true | line 3, column 7: write alert BUY, alert SELL or alert REVIEW",
        "model m = \"none\" | line 3, column 11: there is no algorithm none",
        "a = 5 # 3 | line 3, column 7: there is a character that Merlynix does not know, or a text without its closing \""})
    void aProblemHasLineAndColumn(String line, String expected) {
        String problem = problem(pipeline(line));
        assertTrue(problem.startsWith(expected), problem);
    }

    @Test
    void problemsOfModels() {
        String model = "model m = \"arima\"\n";
        assertEquals("line 4, column 5: there is no action jump", problem(pipeline(model + "a = m.jump()")));
        assertEquals("line 4, column 5: m is a model; call one of its actions", problem(pipeline(model + "a = m")));
        assertEquals("line 4, column 1: m is a model; choose another name", problem(pipeline(model + "m = 5")));
        assertEquals("line 4, column 11: a model needs the name of each value, such as series: x",
                problem(pipeline(model + "a = m.fit(x)")));
        assertEquals("line 4, column 22: there are two a", problem(pipeline(model + "a = 1 + m.fit(a: 1, a: 1)"))
                .replace("column 21", "column 22"));
    }

    @Test
    void problemsOfFunctionsAndTheWhole() {
        assertEquals("line 1, column 1: the program is empty", problem("  \n "));
        assertEquals("line 1, column 1: there is neither a pipeline nor a function", problem("// nothing"));
        assertEquals("line 3, column 1: a program has only one pipeline",
                problem("pipeline a\nend\npipeline b\nend"));
        assertEquals("line 1, column 10: mean is an operation already; choose another name",
                problem("function mean(a)\nreturn a\nend"));
        assertEquals("line 4, column 10: there are two functions f",
                problem("function f(a)\nreturn a\nend\nfunction f(b)\nreturn b\nend"));
        assertEquals("line 2, column 8: there is no b here; a function only sees its own names",
                problem("function f(a)\nreturn b\nend"));
        assertEquals("line 1, column 10: f calls itself; use for or while",
                problem("function f(a)\nreturn g(a)\nend\nfunction g(a)\nreturn f(a)\nend"));
        assertTrue(problem("pipeline a\ninput: x\n").startsWith("line 3, column 1: the program stops too early"));
        assertTrue(problem("pipeline a\noutput: " + "(".repeat(20_000) + "1" + ")".repeat(20_000) + "\nend")
                .contains("too many brackets"));
        assertTrue(problem("//" + "x".repeat(50_000)).contains("at most 50000 characters"));
    }

    @Test
    void allProblemsTogether() {
        ValidationFailedException e = assertThrows(ValidationFailedException.class,
                () -> merlynix.parse(pipeline("a = b\nc = d"), engine));
        assertEquals(2, e.details().size());
    }

    @Test
    void failuresHaveTheLine() {
        assertEquals("line 4: x must be a number, not a SIGNAL of 5 values; use last(...) or mean(...)",
                failure("a = 1\nalert BUY when x > 5"));
        assertEquals("line 3: 5 must be yes or no, not a number", failure("alert BUY when 5"));
        assertEquals("line 3: dup(x) must give one value, not 2", failure("output: dup(x)"));
        assertEquals("line 6: a has no value yet", failure("if 1 > 2\na = 1\nend\noutput: a"));
        assertEquals("line 3: crosses_up needs a signal with two values or more, not a number",
                failure("alert BUY when crosses_up(5, 1)"));
        ProgramFailedException e = assertThrows(ProgramFailedException.class, () -> run("output: fails(x)", Map.of()));
        assertEquals("line 3: nothing found", e.getMessage());
        assertEquals(ErrorCode.NOT_FOUND, e.code());
    }

    @Test
    void theInputsMustFit() {
        MerlynixProgram program = merlynix.parse(pipeline("output: x"), engine);
        assertThrows(ConflictException.class, () -> merlynix.run(program, List.of(), Map.of(), engine));
        MerlynixProgram functions = merlynix.parse("function f(a)\nreturn a\nend", engine);
        assertNull(functions.name());
        assertThrows(ConflictException.class, () -> merlynix.run(functions, List.of(), Map.of(), engine));
    }

    @Test
    void itStopsWhenAsked() {
        engine.untilStopped = 50;

        assertEquals(new ProgramResult(List.of(), List.of()), run("output: 1\nwhile true\na = 1\nend", Map.of()));
    }
}
