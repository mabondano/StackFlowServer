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
import com.merlab.signals.rpn.RPNEngine;
import com.merlab.signals.rpn.RPNOperation;
import com.merlab.signals.rpn.RPNOperationProfiles;
import com.merlab.stackflow.ports.MerLabCorePort;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/**
 * The RPN engine of the server (E2.3): all 41 operations of MerLabCore under their own names. A few need help to run
 * from a text or on a server (inventory of E1.3, ACOMODO_MERLABCORE P4). The help only prepares the arguments; the
 * calculation is always the one of MerLabCore.
 */
final class ServerOperations {

    /** Most multiplications of one operation, a few seconds: a request may not keep a processor busy for hours. */
    private static final double MAX_STEPS = 1e9;

    private ServerOperations() {
    }

    /**
     * A new engine, for one calculation.
     *
     * @param plots receives title and signal of every {@code plot}, instead of opening a window
     * @param saves receives the signal of every {@code save}
     */
    static RPNEngine engine(BiConsumer<String, Signal> plots, Consumer<Signal> saves) {
        RPNEngine engine = new RPNEngine();
        RPNOperationProfiles.registerGeneral(engine);

        help(engine, "scale", 3, "sig1 2.0 false scale", args -> with(args, 2, truth(args.get(2))));
        help(engine, "acor", 2, "sig1 1 acor", args -> with(args, 1, whole(args.get(1))));
        help(engine, "wma", 2, null, args -> with(affordable(args, ((Signal) args.get(0)).size(),
                ((Signal) args.get(1)).size()), 1, weights(args.get(1))));

        // the examples of MerLabCore name their numbers (threshold, min, max), so nobody can type them as they are
        help(engine, "lqr", 2, "sig1 0.5 lqr", args -> args);
        help(engine, "clamp", 3, "sig1 0 1 clamp", args -> args);

        help(engine, "gsinall", 5, null, args -> limited(
                args.get(4) instanceof String ? with(args, 4, truth(args.get(4))) : args,
                ((Number) args.get(0)).doubleValue()));
        help(engine, "gnormall", 3, "8 0 1 gnormall", args -> limited(args, ((Number) args.get(0)).doubleValue()));
        help(engine, "ip", 2, null,
                args -> limited(args, ((Signal) args.get(0)).size() * ((Number) args.get(1)).doubleValue()));

        for (String convolution : List.of("conv", "convR", "convRS")) {
            help(engine, convolution, engine.findOperationByName(convolution).arity(), null,
                    args -> affordable(args, ((Signal) args.get(0)).size(), ((Signal) args.get(1)).size()));
        }
        for (String window : List.of("movavg", "gsmooth")) {
            help(engine, window, 2, null,
                    args -> affordable(args, ((Signal) args.get(0)).size(), ((Number) args.get(1)).doubleValue()));
        }

        // MerLabCore opens a window, and closing it would end the server (DA-010)
        replace(engine, "plot", 2, null, args -> {
            Signal signal = (Signal) args.get(1);
            plots.accept((String) args.get(0), signal);
            return signal;
        });
        // MerLabCore takes its own database from the stack and hides its errors (ACOMODO_MERLABCORE P5)
        replace(engine, "save", 1, "sig1 save", args -> {
            Signal signal = (Signal) args.get(0);
            saves.accept(signal);
            return signal;
        });
        return engine;
    }

    private static void help(RPNEngine engine, String token, int arity, String example, UnaryOperator<List<Object>> prepare) {
        RPNOperation original = engine.findOperationByName(token);
        replace(engine, token, arity, example, args -> original.apply(prepare.apply(args)));
    }

    /** @param example {@code null} keeps the one of MerLabCore */
    private static void replace(RPNEngine engine, String token, int arity, String example,
            Function<List<Object>, Object> calculation) {
        RPNOperation original = engine.findOperationByName(token);
        engine.register(token, new RPNOperation() {
            @Override
            public int arity() {
                return arity;
            }

            @Override
            public Object apply(List<Object> args) {
                return calculation.apply(args);
            }

            @Override
            public String getName() {
                return token;
            }

            @Override
            public String getDescription() {
                return original.getDescription();
            }

            @Override
            public String getExample() {
                return example == null ? original.getExample() : example;
            }

            @Override
            public String getCategory() {
                return original.getCategory();
            }
        });
    }

    private static List<Object> with(List<Object> args, int index, Object value) {
        List<Object> changed = new ArrayList<>(args);
        changed.set(index, value);
        return changed;
    }

    private static Boolean truth(Object value) {
        if ("true".equals(value) || "false".equals(value)) {
            return Boolean.valueOf((String) value);
        }
        throw new IllegalArgumentException("the last argument is true or false");
    }

    private static Integer whole(Object value) {
        double number = (Double) value;
        if (number != Math.rint(number) || Math.abs(number) > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("needs a whole number, not " + number);
        }
        return (int) number;
    }

    private static double[] weights(Object value) {
        return ((Signal) value).getValues().stream().mapToDouble(Double::doubleValue).toArray();
    }

    /** These operations multiply every value of the signal with every value of the kernel or window. */
    private static List<Object> affordable(List<Object> args, double signal, double kernel) {
        if (signal * kernel > MAX_STEPS) {
            throw new IllegalArgumentException("too much to calculate: " + (long) signal + " x " + (long) kernel + " values");
        }
        return args;
    }

    /** One number in the expression could ask for more values than the memory of the server holds. */
    private static List<Object> limited(List<Object> args, double size) {
        if (size > MerLabCorePort.MAX_VALUES) {
            throw new IllegalArgumentException("would create more than " + MerLabCorePort.MAX_VALUES + " values");
        }
        return args;
    }
}
