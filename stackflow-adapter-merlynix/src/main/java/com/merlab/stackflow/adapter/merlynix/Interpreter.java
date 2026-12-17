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

import com.merlab.stackflow.adapter.merlynix.MerlynixParser.*;
import com.merlab.stackflow.domain.error.ProgramFailedException;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.merlynix.ProgramAlert;
import com.merlab.stackflow.domain.merlynix.ProgramResult;
import com.merlab.stackflow.domain.stack.ElementType;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerlynixEngine;
import com.merlab.stackflow.ports.MerlynixEngine.Call;
import com.merlab.stackflow.ports.MerlynixPort;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;

/**
 * One run of a program. A value is a {@link Double}, a {@link Boolean}, a {@link String} or, for all the rest, a
 * {@link StackElement}. Signals are never calculated here: {@link MerlynixEngine} does that.
 */
final class Interpreter {

    /** The engine wants the program to end. */
    private static final class Stopped extends RuntimeException {

        private static final long serialVersionUID = 1L;

        private Stopped() {
            super(null, null, false, false);
        }
    }

    private final ParsedProgram program;
    private final MerlynixEngine engine;
    private final List<StackElement> output = new ArrayList<>();
    private final List<ProgramAlert> alerts = new ArrayList<>();
    private Map<String, Object> names = new HashMap<>();
    private int rounds;
    private int instructions;

    Interpreter(ParsedProgram program, MerlynixEngine engine) {
        this.program = program;
        this.engine = engine;
    }

    ProgramResult run(List<StackElement> inputs, Map<String, StackElement> config) {
        for (int i = 0; i < inputs.size(); i++) {
            names.put(program.inputs().get(i), toValue(inputs.get(i)));
        }
        try {
            for (LineContext line : program.lines()) {
                line(line, config);
            }
        } catch (Stopped e) {
            return new ProgramResult(List.of(), List.of());
        }
        return new ProgramResult(output, alerts);
    }

    StackElement call(String function, List<StackElement> arguments) {
        FunctionDeclContext tree = program.functionTrees().get(function);
        try {
            return toElement(call(tree, arguments.stream().map(Interpreter::toValue).toList(), tree));
        } catch (Stopped e) {
            throw failed(tree, "stopped");
        }
    }

    private void line(LineContext line, Map<String, StackElement> config) {
        switch (line) {
            case ParamContext param -> names.put(param.ID().getText(), param(param, config));
            case OutputContext out -> out.expression().forEach(one -> output.add(toElement(value(one))));
            case AlertContext alert -> {
                if (truth(alert.expression())) {
                    alerts.add(new ProgramAlert(program.name(), alert.ID().getText(),
                            alert.STRING() == null ? program.name() : ParsedProgram.text(alert.STRING())));
                }
            }
            case StepContext step -> run(step.statement());
            default -> {
                // input and model are already there
            }
        }
    }

    private Object param(ParamContext param, Map<String, StackElement> config) {
        String name = param.ID().getText();
        if (config.containsKey(name)) {
            return toValue(config.get(name));
        }
        if (param.expression() == null) {
            throw failed(param, "config has no " + name);
        }
        return value(param.expression());
    }

    /** @return {@code false} after a {@code break}: the loop around it ends */
    private boolean run(StatementContext statement) {
        count(statement);
        switch (statement) {
            case AssignContext assign -> names.put(assign.ID().getText(), value(assign.expression()));
            case ConditionContext condition -> {
                return run(branch(condition, truth(condition.expression())));
            }
            case CountContext loop -> loop(loop);
            case RepeatContext loop -> loop(loop);
            case LeaveContext leave -> {
                return false;
            }
            default -> throw new IllegalStateException("unknown statement " + statement.getClass());
        }
        return true;
    }

    private boolean run(List<StatementContext> statements) {
        for (StatementContext statement : statements) {
            if (!run(statement)) {
                return false;
            }
        }
        return true;
    }

    /** The statements before or after {@code else}. */
    private static List<StatementContext> branch(ConditionContext condition, boolean first) {
        int border = condition.ELSE() == null ? Integer.MAX_VALUE : condition.ELSE().getSymbol().getTokenIndex();
        return condition.statement().stream().filter(one -> first == one.getStart().getTokenIndex() < border).toList();
    }

    private void loop(RepeatContext loop) {
        while (truth(loop.expression())) {
            round(loop);
            if (!run(loop.statement())) {
                return;
            }
        }
    }

    private void loop(CountContext loop) {
        double from = number(loop.expression(0));
        double to = number(loop.expression(1));
        double step = loop.STEP() == null ? 1 : number(loop.expression(2));
        if (step == 0 || !Double.isFinite(from) || !Double.isFinite(to) || !Double.isFinite(step)) {
            throw failed(loop, "for needs finite numbers and a step that is not 0");
        }
        double last = to + step * 1e-9; // 0 to 1 step 0.1 reaches 1
        double now = from;
        for (int i = 1; step > 0 ? now <= last : now >= last; i++) {
            round(loop);
            names.put(loop.ID().getText(), now);
            if (!run(loop.statement())) {
                return;
            }
            now = from + i * step;
        }
    }

    private void round(ParserRuleContext loop) {
        rounds++;
        if (rounds > MerlynixPort.MAX_ROUNDS) {
            throw failed(loop, "more than " + MerlynixPort.MAX_ROUNDS + " rounds; the loop may never end");
        }
        count(loop);
    }

    private void count(ParserRuleContext at) {
        instructions++;
        if (instructions > MerlynixPort.MAX_INSTRUCTIONS) {
            throw failed(at, "more than " + MerlynixPort.MAX_INSTRUCTIONS + " instructions");
        }
        if (engine.isStopped()) {
            throw new Stopped();
        }
    }

    private Object value(ExpressionContext expression) {
        return switch (expression) {
            case GroupContext group -> value(group.expression());
            case AtomContext atom -> atom(atom);
            case ChoiceContext choice -> value(choice.expression(truth(choice.expression(0)) ? 1 : 2));
            case CompareContext compare -> compare(compare);
            case NotContext not -> !truth(not.expression());
            case AndContext and -> truth(and.expression(0)) && truth(and.expression(1));
            case OrContext or -> truth(or.expression(0)) || truth(or.expression(1));
            case ActionContext action -> action(action);
            case NegativeContext negative when isNumber(negative.expression()) ->
                -Double.parseDouble(negative.expression().getText());
            case CallContext call when Builtin.find(call.ID().getText()) != null -> crosses(call);
            case CallContext call when program.functionTrees().containsKey(call.ID().getText()) ->
                call(program.functionTrees().get(call.ID().getText()),
                        call.arguments().argument().stream().map(one -> value(one.expression())).toList(), call);
            default -> calculate(expression);
        };
    }

    private static boolean isNumber(ExpressionContext expression) {
        return expression instanceof AtomContext atom && atom.NUMBER() != null;
    }

    private Object atom(AtomContext atom) {
        if (atom.NUMBER() != null) {
            return Double.valueOf(atom.NUMBER().getText());
        }
        if (atom.STRING() != null) {
            return ParsedProgram.text(atom.STRING());
        }
        if (atom.ID() == null) {
            return atom.TRUE() != null;
        }
        Object value = names.get(atom.ID().getText());
        if (value == null) { // only set inside an if or a loop that did not run
            throw failed(atom, atom.ID().getText() + " has no value yet");
        }
        return value;
    }

    private Object call(FunctionDeclContext function, List<Object> arguments, ParserRuleContext at) {
        count(at);
        List<String> parameters = ParsedProgram.parameters(function);
        if (parameters.size() != arguments.size()) {
            throw failed(at, function.ID(0).getText() + " takes " + parameters.size() + " values, not "
                    + arguments.size());
        }
        Map<String, Object> outside = names;
        names = new HashMap<>();
        for (int i = 0; i < parameters.size(); i++) {
            names.put(parameters.get(i), arguments.get(i));
        }
        run(function.statement());
        Object result = value(function.expression());
        names = outside;
        return result;
    }

    /** Operations inside each other become one RPN expression, so a long signal is translated only once. */
    private Object calculate(ExpressionContext expression) {
        List<String> words = new ArrayList<>();
        Map<String, StackElement> values = new HashMap<>();
        write(expression, words, values);
        List<StackElement> result = at(expression, () -> engine.calculate(words, values));
        if (result.size() != 1) {
            throw failed(expression, expression.getText() + " must give one value, not " + result.size());
        }
        return toValue(result.get(0));
    }

    private void write(ExpressionContext expression, List<String> words, Map<String, StackElement> values) {
        switch (expression) {
            case GroupContext group -> write(group.expression(), words, values);
            case ProductContext product -> {
                write(product.expression(0), words, values);
                write(product.expression(1), words, values);
                words.add(product.MULT() == null ? "/" : "*");
            }
            case SumContext sum -> {
                write(sum.expression(0), words, values);
                write(sum.expression(1), words, values);
                words.add(sum.PLUS() == null ? "-" : "+");
            }
            case NegativeContext negative when !isNumber(negative.expression()) -> {
                write(negative.expression(), words, values);
                write(StackElement.scalar(-1), words, values);
                words.add("*");
            }
            case CallContext call when isOperation(call.ID().getText()) ->
                write(call.ID().getText(), call.arguments(), words, values);
            case ActionContext action when operation(action) != null ->
                write(operation(action), action.arguments(), words, values);
            default -> write(toElement(value(expression)), words, values);
        }
    }

    private void write(String operation, ArgumentsContext arguments, List<String> words,
            Map<String, StackElement> values) {
        arguments.argument().forEach(one -> write(one.expression(), words, values));
        words.add(operation);
    }

    private static void write(StackElement value, List<String> words, Map<String, StackElement> values) {
        String name = "mlnx_" + values.size();
        values.put(name, value);
        words.add(name);
    }

    private boolean isOperation(String name) {
        return Builtin.find(name) == null && !program.functionTrees().containsKey(name);
    }

    /** A function of a saved program, which is an operation too; {@code null} for the action of a model. */
    private String operation(ActionContext action) {
        Token root = ProgramChecker.root(action);
        return root == null || program.models().containsKey(root.getText()) ? null
                : root.getText() + "." + action.word().getText();
    }

    private Object action(ActionContext last) {
        if (operation(last) != null) {
            return calculate(last);
        }
        List<ActionContext> chain = ProgramChecker.chain(last);
        List<Call> calls = new ArrayList<>();
        for (ActionContext action : chain) {
            Map<String, Object> arguments = new LinkedHashMap<>();
            action.arguments().argument().forEach(one -> arguments.put(one.word().getText(), plain(value(one.expression()))));
            calls.add(new Call(action.word().getText(), arguments));
        }
        String model = program.models().get(ProgramChecker.root(chain.get(0)).getText());
        return toValue(at(last, () -> engine.runModel(model, calls)));
    }

    /** As it would stand in JSON: 5, not 5.0, because many algorithms want a whole number. */
    private static Object plain(Object value) {
        if (value instanceof Double number && number == Math.rint(number) && Math.abs(number) <= Integer.MAX_VALUE) {
            return number.intValue();
        }
        return value instanceof StackElement element && !element.isReference() ? element.value() : value;
    }

    private boolean crosses(CallContext call) {
        String name = call.ID().getText();
        Object signal = value(call.arguments().argument(0).expression());
        double limit = number(call.arguments().argument(1).expression());
        if (signal instanceof StackElement element && element.value() instanceof List<?> values && values.size() > 1
                && values.stream().allMatch(Number.class::isInstance)) {
            return Builtin.find(name).happens(values, limit);
        }
        throw failed(call, name + " needs a signal with two values or more, not " + describe(signal));
    }

    private boolean compare(CompareContext compare) {
        double left = number(compare.expression(0));
        double right = number(compare.expression(1));
        if (compare.GT() != null) {
            return left > right;
        }
        if (compare.LT() != null) {
            return left < right;
        }
        if (compare.GE() != null) {
            return left >= right;
        }
        if (compare.LE() != null) {
            return left <= right;
        }
        return compare.EQ() == null ? left != right : left == right;
    }

    private double number(ExpressionContext expression) {
        Object value = value(expression);
        if (value instanceof Double number) {
            return number;
        }
        throw failed(expression, expression.getText() + " must be a number, not " + describe(value)
                + (value instanceof StackElement ? "; use last(...) or mean(...)" : ""));
    }

    private boolean truth(ExpressionContext expression) {
        Object value = value(expression);
        if (value instanceof Boolean yes) {
            return yes;
        }
        throw failed(expression, expression.getText() + " must be yes or no, not " + describe(value));
    }

    private static String describe(Object value) {
        if (value instanceof StackElement element) {
            return "a " + element.type() + " of " + element.size() + " values";
        }
        if (value instanceof Boolean) {
            return "yes or no";
        }
        return value instanceof Double ? "a number" : "a text";
    }

    private static Object toValue(StackElement element) {
        if (element.type() == ElementType.SCALAR && element.value() instanceof Number number) {
            return number.doubleValue();
        }
        return element.type() == ElementType.TEXT && element.value() instanceof String text ? text : element;
    }

    private static StackElement toElement(Object value) {
        if (value instanceof Double number) {
            return StackElement.scalar(number);
        }
        return value instanceof StackElement element ? element : StackElement.text(value.toString());
    }

    /** The engine does not know the line. */
    private static <T> T at(ParserRuleContext place, Supplier<T> work) {
        try {
            return work.get();
        } catch (StackflowException e) {
            throw new ProgramFailedException(place.getStart().getLine(), e);
        }
    }

    private static ProgramFailedException failed(ParserRuleContext place, String reason) {
        return new ProgramFailedException(place.getStart().getLine(), reason);
    }
}
