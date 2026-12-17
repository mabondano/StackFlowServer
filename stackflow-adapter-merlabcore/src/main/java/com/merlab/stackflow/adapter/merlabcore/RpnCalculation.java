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
import com.merlab.signals.math.AlignmentPolicy;
import com.merlab.signals.rpn.RPNEngine;
import com.merlab.signals.rpn.RPNParser;
import com.merlab.signals.rpn.RPNStack;
import com.merlab.stackflow.domain.error.StackflowException;
import com.merlab.stackflow.domain.error.UnprocessableResultException;
import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.ports.MerLabCorePort;
import com.merlab.stackflow.ports.OperationExtensions;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * One calculation on an RPN stack of MerLabCore (E2.3), from the elements of StackFlow to the result. Operations and
 * numbers go through {@link RPNParser}; what that parser cannot read is put on the stack here: texts, {@code true},
 * {@code false} and variables that are no signals.
 */
final class RpnCalculation {

    private static final Logger LOG = Logger.getLogger(RpnCalculation.class.getName());

    private static final String PAD = "pad";

    /** MerLabCore calculates these only with signals. */
    private static final Set<String> ARITHMETIC = Set.of("+", "-", "*", "/");

    private final StackElementCodec codec = new StackElementCodec();
    private final List<StackElement> plots = new ArrayList<>();
    private final List<String> saved = new ArrayList<>();
    private final Function<StackElement, String> store;
    private final OperationExtensions extensions;
    private final RPNEngine engine = ServerOperations.engine(this::plot, this::save);
    private final RPNParser parser = new RPNParser(engine);
    private final RPNStack stack = new RPNStack();
    private final Deque<Integer> sizes = new ArrayDeque<>();
    private long values;
    private boolean pad;
    private boolean withOptions;
    private AlignmentPolicy alignment;
    private RuntimeException notStored;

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

    RpnCalculation(List<StackElement> inputs, Function<StackElement, String> store) {
        this(inputs, store, OperationExtensions.NONE);
    }

    /** @param extensions their operations work like those of MerLabCore (L1.4, N2.4) */
    RpnCalculation(List<StackElement> inputs, Function<StackElement, String> store, OperationExtensions extensions) {
        this.store = store;
        this.extensions = extensions;
        inputs.forEach(this::push);
    }

    /** @throws Problem if a token is unknown, before anything is calculated, or an operation fails */
    void run(List<String> tokens, Map<String, StackElement> variables) {
        check(tokens, variables);
        for (int i = 0; i < tokens.size(); i++) {
            try {
                step(tokens.get(i), variables);
            } catch (StackflowException ex) {
                throw ex;
            } catch (RuntimeException ex) {
                passOn(ex);
                throw new Problem(place(tokens, i) + ": ", ex.getMessage(), ex);
            }
        }
    }

    /** @throws Problem if a token is unknown */
    void check(List<String> tokens, Map<String, StackElement> variables) {
        for (int i = 0; i < tokens.size(); i++) {
            if (!known(tokens.get(i), variables)) {
                throw new Problem(place(tokens, i) + " ", "is no operation, variable or number", null);
            }
        }
    }

    /** One operation with {@link OperationOptions}. */
    void run(String token, Map<String, Object> options) {
        OperationOptions chosen = OperationOptions.of(token, engine.findOperationByName(token), options);
        alignment = chosen.alignment();
        withOptions = !options.isEmpty();
        if (chosen.variant() != null) {
            engine.register(token, chosen.variant());
        }
        run(List.of(token), Map.of());
    }

    RpnResult result() {
        Deque<StackElement> elements = new ArrayDeque<>();
        while (stack.size() > 0) {
            elements.addFirst(codec.encode(stack.pop()));
        }
        return new RpnResult(List.copyOf(elements), plots, saved);
    }

    private boolean known(String token, Map<String, StackElement> variables) {
        return engine.hasOp(token) || StackWords.find(token) != null || PAD.equals(token)
                || variables.containsKey(token) || literal(token) || number(token) || extensions.operation(token) != null;
    }

    private void step(String token, Map<String, StackElement> variables) {
        if (PAD.equals(token)) {
            pad = true;
        } else if (StackWords.find(token) != null) {
            word(StackWords.find(token));
        } else if (!withOptions && ARITHMETIC.contains(token) && stack.size() > 1 && withNumber()) {
            arithmetic(token);
        } else if (engine.hasOp(token)) {
            operation(token);
        } else if (variables.containsKey(token)) {
            push(variables.get(token));
        } else if (literal(token)) {
            push(StackElement.text(quoted(token) ? token.substring(1, token.length() - 1) : token));
        } else if (number(token)) {
            parse(List.of(token));
            grow(1);
        } else {
            apply(token);
        }
    }

    /** An operation that MerLabCore does not have (DA-027). */
    private void word(StackWords.Word word) {
        int arity = word.arity();
        if (stack.size() < arity) {
            throw tooFew(arity);
        }
        String types = types(arity);
        LinkedList<Object> inputs = new LinkedList<>();
        for (int i = 0; i < arity; i++) {
            inputs.addFirst(stack.pop());
        }
        Map<Object, Integer> known = new IdentityHashMap<>();
        for (int i = arity - 1; i >= 0; i--) {
            int size = sizes.pop();
            known.put(inputs.get(i), size);
            values -= size;
        }
        List<Object> results;
        try {
            results = word.calculation().apply(inputs);
        } catch (ClassCastException ex) {
            throw new IllegalArgumentException("does not work with " + types, ex);
        }
        for (Object result : results) {
            grow(known.getOrDefault(result, size(result)));
            stack.push(result);
        }
    }

    /** An operation of a plugin, which is foreign code, so its result is checked; or a function of a program. */
    private void apply(String token) {
        OperationExtensions.Added operation = extensions.operation(token);
        if (operation == null) {
            throw new IllegalArgumentException("its plugin or program was removed in this moment");
        }
        int arity = operation.descriptor().arity();
        if (stack.size() < arity) {
            throw tooFew(arity);
        }
        Deque<StackElement> inputs = new ArrayDeque<>();
        for (int i = 0; i < arity; i++) {
            inputs.addFirst(codec.encode(stack.pop()));
            values -= sizes.pop();
        }
        List<StackElement> results;
        try {
            results = List.copyOf(operation.calculation().apply(List.copyOf(inputs)));
        } catch (StackflowException | IllegalArgumentException ex) {
            throw ex;
        } catch (RuntimeException | LinkageError | StackOverflowError ex) {
            LOG.log(Level.WARNING, "The operation " + token + " of a plugin failed", ex);
            throw new UnprocessableResultException("The operation " + token + " of a plugin failed: "
                    + ex.getClass().getSimpleName(), null);
        }
        if (results.stream().anyMatch(StackElement::isReference)) {
            throw new UnprocessableResultException("The operation " + token + " of a plugin left a reference, not values",
                    null);
        }
        results.forEach(this::push);
    }

    private void push(StackElement element) {
        stack.push(codec.decode(element));
        grow(element.size());
    }

    /** A long expression could fill the memory of the server with large signals, one after the other. */
    private void grow(int size) {
        sizes.push(size);
        values += size;
        if (values > MerLabCorePort.MAX_VALUES) {
            throw new IllegalArgumentException("more than " + MerLabCorePort.MAX_VALUES + " values at the same time");
        }
    }

    private boolean withNumber() {
        Object top = stack.pop();
        Object below = stack.peek();
        stack.push(top);
        return top instanceof Number && (below instanceof Number || below instanceof Signal)
                || below instanceof Number && top instanceof Signal;
    }

    /**
     * {@code + - * /} also take numbers (DA-012, point 4, and DA-027). The engine of MerLabCore still calculates: a number
     * is a signal that repeats it, as long as the other one.
     */
    private void arithmetic(String token) {
        Object second = stack.pop();
        Object first = stack.pop();
        stack.push(asSignal(first, second));
        stack.push(asSignal(second, first));
        operation(token);
        if (first instanceof Number && second instanceof Number) {
            stack.push(((Signal) stack.pop()).get(0));
        }
    }

    private static Object asSignal(Object value, Object other) {
        return value instanceof Number number
                ? new Signal(Collections.nCopies(other instanceof Signal signal ? signal.size() : 1, number.doubleValue()))
                : value;
    }

    private void operation(String token) {
        int arity = engine.findOperationByName(token).arity();
        if (stack.size() < arity) {
            throw tooFew(arity);
        }
        String types = types(arity);
        try {
            boolean addition = "+".equals(token);
            if (alignment == null) {
                parse(addition && pad ? List.of(PAD, token) : List.of(token));
            } else {
                engine.execute(token, stack, alignment);
            }
            if (addition || "+pwz".equals(token)) {
                pad = false; // as in the parser: it counts for one addition
            }
            for (int i = 0; i < arity; i++) {
                values -= sizes.pop();
            }
            grow(size(stack.peek()));
        } catch (StackflowException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            passOn(ex);
            boolean wrongType = ex instanceof ClassCastException || ex.getCause() instanceof ClassCastException;
            if (wrongType || ex.getMessage() == null) {
                throw new IllegalArgumentException("does not work with " + types, ex);
            }
            // without a check of its own, MerLabCore only fails when it reads or creates a list
            boolean emptyOrNegative = ex instanceof IndexOutOfBoundsException || ex instanceof NegativeArraySizeException
                    || ex.getMessage().startsWith("Illegal Capacity");
            throw new IllegalArgumentException(
                    emptyOrNegative ? "a signal is empty or a number is too small or too large" : ex.getMessage(), ex);
        }
    }

    private IllegalArgumentException tooFew(int arity) {
        return new IllegalArgumentException("needs " + arity + (arity == 1 ? " element" : " elements")
                + ", the stack has " + stack.size());
    }

    private void parse(List<String> tokens) {
        parser.parseAndExecute(tokens, Map.of(), stack);
    }

    private void plot(String title, Signal signal) {
        StackElement shown = codec.encode(signal).withMeta("title", title);
        codec.remember(signal, shown);
        plots.add(shown);
        values += shown.size(); // it stays until the end
    }

    private void save(Signal signal) {
        StackElement element = codec.encode(signal);
        String reference;
        try {
            reference = store.apply(element);
        } catch (RuntimeException ex) {
            notStored = ex;
            throw ex;
        }
        saved.add(reference);
        codec.remember(signal, element.withMeta("ref", reference));
    }

    /** A problem with the database is not the fault of the expression. */
    private void passOn(RuntimeException ex) {
        if (ex == notStored) {
            throw ex;
        }
    }

    private static int size(Object value) {
        if (value instanceof Signal signal) {
            return signal.size();
        }
        return value instanceof List<?> complex ? 2 * complex.size() : 1;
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
