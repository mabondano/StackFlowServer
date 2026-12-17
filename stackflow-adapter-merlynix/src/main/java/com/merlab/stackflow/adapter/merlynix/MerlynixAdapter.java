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

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.merlynix.ProgramResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerlynixEngine;
import com.merlab.stackflow.ports.MerlynixPort;
import com.merlab.stackflow.ports.MerlynixProgram;
import java.util.List;
import java.util.Map;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;

/** {@link MerlynixPort} with ANTLR. It keeps nothing, so every thread can use it. */
public class MerlynixAdapter implements MerlynixPort {

    @Override
    public MerlynixProgram parse(String code, MerlynixEngine engine) {
        Problems problems = new Problems();
        if (code == null || code.isBlank()) {
            problems.add(1, 0, "the program is empty");
        } else if (code.length() > MAX_CODE) {
            problems.add(1, 0, "a program has at most " + MAX_CODE + " characters");
        }
        problems.stopIfAny();
        try {
            MerlynixLexer lexer = new MerlynixLexer(CharStreams.fromString(code));
            MerlynixParser parser = new MerlynixParser(new CommonTokenStream(lexer));
            lexer.removeErrorListeners();
            parser.removeErrorListeners();
            lexer.addErrorListener(problems);
            parser.addErrorListener(problems);
            MerlynixParser.ProgramContext tree = parser.program();
            problems.stopIfAny(); // a wrong tree would only give more of them
            ParsedProgram program = new ParsedProgram(tree, problems);
            problems.stopIfAny();
            new ProgramChecker(program, engine, problems).check();
            problems.stopIfAny();
            return program;
        } catch (StackOverflowError e) {
            problems.add(1, 0, "too many brackets or blocks inside each other");
            throw problems.toException();
        }
    }

    @Override
    public ProgramResult run(MerlynixProgram program, List<StackElement> inputs, Map<String, StackElement> config,
            MerlynixEngine engine) {
        if (program.name() == null) {
            throw new ConflictException("The program has no pipeline, only functions");
        }
        if (inputs.size() != program.inputs().size()) {
            throw new ConflictException(program.name() + " needs " + program.inputs().size() + " inputs "
                    + program.inputs() + ", not " + inputs.size());
        }
        return new Interpreter((ParsedProgram) program, engine).run(inputs, config);
    }

    @Override
    public StackElement call(MerlynixProgram program, String function, List<StackElement> arguments,
            MerlynixEngine engine) {
        ParsedProgram parsed = (ParsedProgram) program;
        if (!parsed.functionTrees().containsKey(function)) {
            throw new NotFoundException("The program has no function " + function);
        }
        return new Interpreter(parsed, engine).call(function, arguments);
    }
}
