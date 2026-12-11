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

import com.merlab.stackflow.domain.stack.StackElement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Runnable example (E5): every RPN operation of MerLabCore once, without the server. NetBeans: right click, Run File; no
 * arguments. Change the prices or the expressions and run it again.
 */
public final class OperationsExample {

    private OperationsExample() {
    }

    public static void main(String[] args) {
        Map<String, StackElement> names = Map.of(
                "prices", StackElement.signal(List.of(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3)),
                "other", StackElement.signal(List.of(50.0, 51.0, 54.0, 52.0, 53.0, 55.0, 54.0, 56.0)),
                "wave", StackElement.signal(List.of(0.0, 2.0, 0.0, -2.0, 0.0, 2.0, 0.0, -2.0)),
                "three", StackElement.signal(List.of(1.0, 2.0, 3.0)),
                "weights", StackElement.vector(List.of(0.2, 0.3, 0.5)));
        MerLabCoreAdapter merLabCore = new MerLabCoreAdapter();
        EXPRESSIONS.forEach((title, expressions) -> {
            System.out.println("\n" + title);
            for (String expression : expressions) {
                List<String> tokens = Pattern.compile("'[^']*'|\\S+").matcher(expression).results().map(one -> one.group())
                        .toList();
                Object result = merLabCore.evaluate(tokens, List.of(), names).stack().get(0).value();
                System.out.printf("  %-32s %s%n", expression, result);
            }
        });
    }

    private static final Map<String, List<String>> EXPRESSIONS = new LinkedHashMap<>();

    static {
        EXPRESSIONS.put("Add, subtract, multiply, divide", List.of("prices other +", "prices other -", "prices other *",
                "prices 1.19 *", "prices other /"));
        EXPRESSIONS.put("Signals of different length", List.of("prices three +pwz", "pad prices three +"));
        EXPRESSIONS.put("Adjust values",
                List.of("prices norm", "prices 2 false scale", "prices 102 105 clamp", "prices other 0.25 blend"));
        EXPRESSIONS.put("Change the resolution", List.of("prices 2 dec", "three 4 ip"));
        EXPRESSIONS.put("Derivative and integral", List.of("prices deriv", "three intg"));
        EXPRESSIONS.put("Convolutions", List.of("prices three conv", "prices three convR", "prices three 2 convRS"));
        EXPRESSIONS.put("Filters", List.of("prices 0.3 lpf", "prices 0.9 hpf", "prices 0.3 0.9 bpf"));
        EXPRESSIONS.put("Spectrum and autocorrelation", List.of("wave fft", "wave 4 acor"));
        EXPRESSIONS.put("Smoothing", List.of("prices 3 movavg", "prices weights wma", "prices 1 gsmooth"));
        EXPRESSIONS.put("Basic measures",
                List.of("prices mean", "prices median", "prices min", "prices max", "prices range"));
        EXPRESSIONS.put("Spread and shape", List.of("prices var", "prices std", "prices skew", "prices kurt"));
        EXPRESSIONS.put("Zero crossings and long tail", List.of("wave zcr", "prices 104 lqr"));
        EXPRESSIONS.put("Generate", List.of("gsin", "8 1 1 0 false gsinall", "gnorm", "5 100 5 gnormall"));
        EXPRESSIONS.put("Show", List.of("'Prices' prices plot"));
    }
}
