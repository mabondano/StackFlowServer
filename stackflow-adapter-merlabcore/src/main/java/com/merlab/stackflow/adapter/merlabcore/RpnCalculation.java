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
import com.merlab.signals.data.DataSet;
import com.merlab.signals.rpn.RPNEngine;
import com.merlab.signals.rpn.RPNParser;
import com.merlab.signals.rpn.RPNStack;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/**
 * One calculation on an RPN stack of MerLabCore (E2.3), from the elements of StackFlow to the result. Operations and
 * numbers go through {@link RPNParser}; what that parser cannot read is put on the stack here: texts, {@code true},
 * {@code false} and variables that are no signals.
 */
final class RpnCalculation {

    private static final String PAD = "pad";

    private final StackElementCodec codec = new StackElementCodec();
    private final List<StackElement> plots = new ArrayList<>();
    private final RPNEngine engine = ServerOperations.engine(this::plot);
    private final RPNParser parser = new RPNParser(engine);
    private final RPNStack stack = new RPNStack();
    private boolean pad;

    /** A token that cannot be done; the message is for the client and names it. */
    static final class Problem extends RuntimeException {

        private static final long serialVersionUID = 1L;

        private final String reason;

        private Problem(String place, String reason, Throwable cause) {
            super(place + reason, cause);
            this.reason = reason;
        }

        /** The message without the place, for a single operation. */
        String reason() {
            return reason;
        }
    }

    RpnCalculation(List<StackElement> inputs) {
        inputs.forEach(element -> stack.push(codec.decode(element)));
    }

    /** @throws Problem if a token is unknown, before anything is calculated, or an operation fails */
    void run(List<String> tokens, Map<String, StackElement> variables) {
        for (int i = 0; i < tokens.size(); i++) {
            if (!known(tokens.get(i), variables)) {
                throw new Problem(place(tokens, i) + " ", "is no operation, variable or number", null);
            }
        }
        for (int i = 0; i < tokens.size(); i++) {
            try {
                step(tokens.get(i), variables);
            } catch (StackflowException ex) {
                throw ex;
            } catch (RuntimeException ex) {
                throw new Problem(place(tokens, i) + ": ", ex.getMessage(), ex);
            }
        }
    }

    RpnResult result() {
        Deque<StackElement> elements = new ArrayDeque<>();
        while (stack.size() > 0) {
            elements.addFirst(codec.encode(stack.pop()));
        }
        return new RpnResult(List.copyOf(elements), plots);
    }

    private boolean known(String token, Map<String, StackElement> variables) {
        return engine.hasOp(token) || PAD.equals(token) || variables.containsKey(token) || literal(token) || number(token);
    }

    private void step(String token, Map<String, StackElement> variables) {
        if (PAD.equals(token)) {
            pad = true;
        } else if (engine.hasOp(token)) {
            operation(token);
        } else if (variables.containsKey(token)) {
            stack.push(codec.decode(variables.get(token)));
        } else if (literal(token)) {
            stack.push(quoted(token) ? token.substring(1, token.length() - 1) : token);
        } else {
            parse(List.of(token));
        }
    }

    private void operation(String token) {
        int arity = engine.findOperationByName(token).arity();
        if (stack.size() < arity) {
            throw new IllegalArgumentException("needs " + arity + (arity == 1 ? " element" : " elements")
                    + ", the stack has " + stack.size());
        }
        String types = types(arity);
        try {
            boolean addition = "+".equals(token);
            parse(addition && pad ? List.of(PAD, token) : List.of(token));
            if (addition || "+pwz".equals(token)) {
                pad = false; // as in the parser: it counts for one addition
            }
        } catch (StackflowException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            boolean wrongType = ex instanceof ClassCastException || ex.getCause() instanceof ClassCastException;
            throw new IllegalArgumentException(
                    wrongType || ex.getMessage() == null ? "does not work with " + types : ex.getMessage(), ex);
        }
    }

    private void parse(List<String> tokens) {
        parser.parseAndExecute(tokens, Map.of(), stack);
    }

    private void plot(String title, Signal signal) {
        StackElement shown = codec.encode(signal).withMeta("title", title);
        codec.remember(signal, shown);
        plots.add(shown);
    }

    /** The types of the top elements, bottom first. */
    private String types(int count) {
        Deque<Object> top = new ArrayDeque<>();
        for (int i = 0; i < count; i++) {
            top.addFirst(stack.pop());
        }
        top.forEach(stack::push);
        return String.join(", ", top.stream().map(RpnCalculation::type).toList());
    }

    private static String type(Object value) {
        if (value instanceof Signal) {
            return "SIGNAL";
        }
        if (value instanceof Number) {
            return "SCALAR";
        }
        if (value instanceof String) {
            return "TEXT";
        }
        if (value instanceof DataSet) {
            return "DATASET";
        }
        return value instanceof StackElement element ? element.type().name() : "COMPLEX_VECTOR";
    }

    private static String place(List<String> tokens, int index) {
        return "Token " + (index + 1) + ", " + tokens.get(index);
    }

    private static boolean literal(String token) {
        return "true".equals(token) || "false".equals(token) || quoted(token);
    }

    private static boolean quoted(String token) {
        return token.length() > 1 && (token.charAt(0) == '"' || token.charAt(0) == '\'');
    }

    private static boolean number(String token) {
        try {
            Double.parseDouble(token);
            return true;
        } catch (NumberFormatException ex) {
            return false;
        }
    }
}
