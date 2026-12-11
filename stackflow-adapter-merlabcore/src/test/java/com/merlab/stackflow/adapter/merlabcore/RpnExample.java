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

import com.merlab.stackflow.domain.stack.RpnResult;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.List;
import java.util.Map;

/**
 * Runnable example (E2.5): what {@code POST /stack/evaluate} calculates, without the server. NetBeans: right click, Run
 * File; no arguments. Change the prices or the expressions and run it again.
 */
public final class RpnExample {

    private RpnExample() {
    }

    public static void main(String[] args) {
        StackElement prices = StackElement.signal(List.of(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3));
        MerLabCoreAdapter merLabCore = new MerLabCoreAdapter();
        for (String expression : List.of("prices mean", "prices 3 movavg", "prices 2 false scale", "prices prices +",
                "'Prices' prices plot mean")) {
            RpnResult result = merLabCore.evaluate(List.of(expression.split(" ")), List.of(), Map.of("prices", prices));
            System.out.println(expression + "  ->  " + result.stack().get(0).value());
            result.plots().forEach(plot -> System.out.println("    to draw: " + plot.meta().get("title") + " " + plot.value()));
        }
    }
}
