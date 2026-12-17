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

import com.merlab.stackflow.adapter.merlynix.MerlynixParser.FunctionDeclContext;
import com.merlab.stackflow.adapter.merlynix.MerlynixParser.InputContext;
import com.merlab.stackflow.adapter.merlynix.MerlynixParser.LineContext;
import com.merlab.stackflow.adapter.merlynix.MerlynixParser.ModelContext;
import com.merlab.stackflow.adapter.merlynix.MerlynixParser.OutputContext;
import com.merlab.stackflow.adapter.merlynix.MerlynixParser.ParamContext;
import com.merlab.stackflow.adapter.merlynix.MerlynixParser.PipelineDeclContext;
import com.merlab.stackflow.adapter.merlynix.MerlynixParser.ProgramContext;
import com.merlab.stackflow.domain.merlynix.ProgramFunction;
import com.merlab.stackflow.domain.merlynix.ProgramParam;
import com.merlab.stackflow.ports.MerlynixProgram;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.TerminalNode;

/** The tree of a program and what is declared in it. It does not change, so many runs can share it. */
final class ParsedProgram implements MerlynixProgram {

    private final String name;
    private final List<LineContext> lines;
    private final List<String> inputs = new ArrayList<>();
    private final List<ProgramParam> params = new ArrayList<>();
    private final Map<String, String> models = new LinkedHashMap<>();
    private final Map<String, FunctionDeclContext> functions = new LinkedHashMap<>();
    private int outputs;

    ParsedProgram(ProgramContext tree, Problems problems) {
        for (FunctionDeclContext function : tree.functionDecl()) {
            Token at = function.ID(0).getSymbol();
            if (functions.putIfAbsent(at.getText(), function) != null) {
                problems.add(at, "there are two functions " + at.getText());
            }
        }
        List<PipelineDeclContext> pipelines = tree.pipelineDecl();
        if (pipelines.size() > 1) {
            problems.add(pipelines.get(1).getStart(), "a program has only one pipeline");
        }
        if (pipelines.isEmpty() && functions.isEmpty()) {
            problems.add(1, 0, "there is neither a pipeline nor a function");
        }
        name = pipelines.isEmpty() ? null : pipelines.get(0).ID().getText();
        lines = pipelines.isEmpty() ? List.of() : pipelines.get(0).line();
        once(InputContext.class, "input", problems);
        once(OutputContext.class, "output", problems);
        for (LineContext line : lines) {
            if (line instanceof InputContext input) {
                input.ID().forEach(one -> inputs.add(one.getText()));
            } else if (line instanceof OutputContext output) {
                outputs = output.expression().size();
            } else if (line instanceof ParamContext param) {
                params.add(new ProgramParam(param.ID().getText(), param.expression() == null));
            } else if (line instanceof ModelContext model) {
                models.put(model.ID().getText(), text(model.STRING()));
            }
        }
    }

    private void once(Class<? extends LineContext> kind, String word, Problems problems) {
        lines.stream().filter(kind::isInstance).skip(1).findFirst().ifPresent(second -> problems.add(second.getStart(),
                "only one line " + word + " is possible; write " + word + ": a, b"));
    }

    /** A text without its quotes. */
    static String text(TerminalNode string) {
        return string.getText().substring(1, string.getText().length() - 1);
    }

    static List<String> parameters(FunctionDeclContext function) {
        return function.ID().stream().skip(1).map(TerminalNode::getText).toList();
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<String> inputs() {
        return List.copyOf(inputs);
    }

    @Override
    public List<ProgramParam> params() {
        return List.copyOf(params);
    }

    @Override
    public int outputs() {
        return outputs;
    }

    @Override
    public List<ProgramFunction> functions() {
        return functions.entrySet().stream().map(one -> new ProgramFunction(one.getKey(), parameters(one.getValue())))
                .toList();
    }

    List<LineContext> lines() {
        return lines;
    }

    Map<String, FunctionDeclContext> functionTrees() {
        return functions;
    }

    /** What stands behind each {@code model}. */
    Map<String, String> models() {
        return models;
    }
}
