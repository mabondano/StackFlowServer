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
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.operation.OperationDescriptor;
import com.merlab.stackflow.domain.pipeline.ConfigNames;
import com.merlab.stackflow.ports.MerlynixEngine;
import com.merlab.stackflow.ports.MerlynixEngine.Call;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.TerminalNode;

/**
 * Finds what is wrong before a program runs: names, operations, how many arguments they take, and models. Whether a value is
 * a signal or a number is only known when it runs.
 */
final class ProgramChecker {

    private static final Set<String> SIGNALS = Set.of("BUY", "SELL", "REVIEW");

    private final ParsedProgram program;
    private final MerlynixEngine engine;
    private final Problems problems;

    /** Which functions each function calls. */
    private final Map<String, Set<String>> calls = new HashMap<>();

    /** Names that have a value at this point of the text. */
    private Set<String> names = new HashSet<>();

    private final Map<String, String> models = new HashMap<>();
    private String function;
    private int loops;

    ProgramChecker(ParsedProgram program, MerlynixEngine engine, Problems problems) {
        this.program = program;
        this.engine = engine;
        this.problems = problems;
    }

    void check() {
        program.functionTrees().forEach(this::function);
        function = null;
        program.functionTrees().forEach((name, tree) -> {
            if (reaches(name, name, new HashSet<>())) {
                problems.add(tree.ID(0).getSymbol(), name + " calls itself; use for or while");
            }
        });
        names = new HashSet<>();
        program.lines().forEach(this::line);
    }

    private boolean reaches(String from, String to, Set<String> seen) {
        for (String next : calls.getOrDefault(from, Set.of())) {
            if (next.equals(to) || seen.add(next) && reaches(next, to, seen)) {
                return true;
            }
        }
        return false;
    }

    private void function(String name, FunctionDeclContext tree) {
        function = name;
        if (engine.operation(name) != null || Builtin.find(name) != null) {
            problems.add(tree.ID(0).getSymbol(), name + " is an operation already; choose another name");
        }
        names = new HashSet<>();
        for (TerminalNode parameter : tree.ID().subList(1, tree.ID().size())) {
            declare(parameter.getSymbol());
        }
        tree.statement().forEach(this::statement);
        expression(tree.expression());
    }

    private void line(LineContext line) {
        switch (line) {
            case InputContext input -> input.ID().forEach(name -> declare(name.getSymbol()));
            case ParamContext param -> param(param);
            case ModelContext model -> model(model);
            case OutputContext output -> output.expression().forEach(this::expression);
            case AlertContext alert -> {
                if (!SIGNALS.contains(alert.ID().getText())) {
                    problems.add(alert.ID().getSymbol(), "write alert BUY, alert SELL or alert REVIEW");
                }
                expression(alert.expression());
            }
            case StepContext step -> statement(step.statement());
            default -> throw new IllegalStateException("unknown line " + line.getClass());
        }
    }

    private void param(ParamContext param) {
        if (param.expression() != null) {
            expression(param.expression());
        }
        Token name = param.ID().getSymbol();
        declare(name);
        if (engine.operation(name.getText()) != null) {
            problems.add(name, name.getText() + " is an operation; a param needs another name");
        } else if (!ConfigNames.isName(name.getText())) {
            problems.add(name, "a param begins with a letter and is not called stack");
        }
    }

    private void model(ModelContext model) {
        Token name = model.ID().getSymbol();
        String what = ParsedProgram.text(model.STRING());
        declare(name);
        names.remove(name.getText());
        models.put(name.getText(), what);
        try {
            engine.checkModel(what);
        } catch (ValidationFailedException e) {
            problems.add(model.STRING().getSymbol(), reason(e));
        }
    }

    /** A name of a line {@code input}, {@code param} or {@code model}, or of a function. */
    private void declare(Token name) {
        if (models.containsKey(name.getText()) || !names.add(name.getText())) {
            problems.add(name, "there is already a " + name.getText());
        }
    }

    private void assign(Token name) {
        if (models.containsKey(name.getText())) {
            problems.add(name, name.getText() + " is a model; choose another name");
        }
        names.add(name.getText());
    }

    private void statement(StatementContext statement) {
        switch (statement) {
            case AssignContext assign -> {
                expression(assign.expression());
                assign(assign.ID().getSymbol());
            }
            case ConditionContext condition -> {
                expression(condition.expression());
                condition.statement().forEach(this::statement);
            }
            case CountContext count -> {
                count.expression().forEach(this::expression);
                assign(count.ID().getSymbol());
                loop(count.statement());
            }
            case RepeatContext repeat -> {
                expression(repeat.expression());
                loop(repeat.statement());
            }
            case LeaveContext leave -> {
                if (loops == 0) {
                    problems.add(leave.getStart(), "break is only possible inside for or while");
                }
            }
            default -> throw new IllegalStateException("unknown statement " + statement.getClass());
        }
    }

    private void loop(List<StatementContext> statements) {
        loops++;
        statements.forEach(this::statement);
        loops--;
    }

    private void expression(ExpressionContext expression) {
        switch (expression) {
            case ActionContext action -> action(action);
            case CallContext call -> call(call.ID().getSymbol(), call.ID().getText(), call.arguments());
            case AtomContext atom -> {
                if (atom.ID() != null) {
                    name(atom.ID().getSymbol());
                }
            }
            default -> expression.children.stream().filter(ExpressionContext.class::isInstance)
                    .forEach(child -> expression((ExpressionContext) child));
        }
    }

    private void name(Token name) {
        if (models.containsKey(name.getText())) {
            problems.add(name, name.getText() + " is a model; call one of its actions");
        } else if (!names.contains(name.getText())) {
            problems.add(name, "there is no " + name.getText() + " here" + (function == null ? ""
                    : "; a function only sees its own names"));
        }
    }

    private void call(Token at, String name, ArgumentsContext arguments) {
        for (ArgumentContext argument : arguments.argument()) {
            if (argument.word() != null) {
                problems.add(argument.getStart(), name + " takes its values without names");
            }
            expression(argument.expression());
        }
        int expected;
        if (Builtin.find(name) != null) {
            expected = Builtin.ARGUMENTS;
        } else if (program.functionTrees().containsKey(name)) {
            expected = ParsedProgram.parameters(program.functionTrees().get(name)).size();
            if (function != null) {
                calls.computeIfAbsent(function, one -> new HashSet<>()).add(name);
            }
        } else {
            OperationDescriptor operation = engine.operation(name);
            if (operation == null) {
                problems.add(at, "there is no operation or function " + name);
                return;
            }
            expected = operation.arity();
        }
        int given = arguments.argument().size();
        if (given != expected) {
            problems.add(at, name + " takes " + expected + (expected == 1 ? " value" : " values") + ", not " + given);
        }
    }

    /** {@code m.fit(series: x).forecast(horizon: 5)}, or a function of a saved program: {@code averages.smooth(x, 5)}. */
    private void action(ActionContext last) {
        List<ActionContext> chain = chain(last);
        Token root = root(chain.get(0));
        String model = root == null ? null : models.get(root.getText());
        if (model != null) {
            calls(root, model, chain);
        } else if (root != null && chain.size() == 1 && !names.contains(root.getText())) {
            call(root, root.getText() + "." + last.word().getText(), last.arguments());
        } else {
            problems.add(last.word().getStart(), "only a model has actions such as " + last.word().getText());
        }
    }

    private void calls(Token root, String model, List<ActionContext> chain) {
        List<Call> wanted = new ArrayList<>();
        boolean named = true;
        for (ActionContext action : chain) {
            Map<String, Object> arguments = new LinkedHashMap<>();
            for (ArgumentContext argument : action.arguments().argument()) {
                expression(argument.expression());
                if (argument.word() == null) {
                    problems.add(argument.getStart(), "a model needs the name of each value, such as series: x");
                    named = false;
                } else if (arguments.containsKey(argument.word().getText())) {
                    problems.add(argument.getStart(), "there are two " + argument.word().getText());
                } else {
                    arguments.put(argument.word().getText(), null);
                }
            }
            wanted.add(new Call(action.word().getText(), arguments));
        }
        if (named) {
            try {
                engine.checkCalls(model, wanted);
            } catch (ValidationFailedException e) {
                problems.add(root, reason(e));
            }
        }
    }

    /** The calls in the order in which they happen. */
    static List<ActionContext> chain(ActionContext last) {
        List<ActionContext> chain = new ArrayList<>();
        ParserRuleContext one = last;
        while (one instanceof ActionContext action) {
            chain.add(0, action);
            one = action.expression();
        }
        return chain;
    }

    /** The name before the first point; {@code null} if something else stands there. */
    static Token root(ActionContext first) {
        return first.expression() instanceof AtomContext atom && atom.ID() != null ? atom.ID().getSymbol() : null;
    }

    private static String reason(ValidationFailedException e) {
        return e.details().isEmpty() ? e.getMessage() : e.details().get(0).message();
    }
}
