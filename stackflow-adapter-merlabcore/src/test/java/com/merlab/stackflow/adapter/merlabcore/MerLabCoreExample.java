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
import com.merlab.signals.ml.KMeansProcessor2;
import com.merlab.signals.rpn.RPNParser;
import com.merlab.signals.rpn.RPNStack;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Runnable example (E1.2): MerLabCore used from StackFlowServer, without the server. NetBeans: right click, Run File;
 * no arguments. Change the numbers and run it again.
 */
public final class MerLabCoreExample {

    private MerLabCoreExample() {
    }

    public static void main(String[] args) {
        Signal prices = new Signal(List.of(101.2, 101.9, 103.4, 102.8, 104.1, 105.0, 104.2, 106.3));
        for (String expression : List.of("prices norm", "prices 3 movavg", "prices deriv", "prices mean")) {
            RPNStack stack = new RPNStack();
            new RPNParser().parseAndExecute(expression, Map.of("prices", prices), stack);
            System.out.println("RPN  " + expression + "  ->  " + text(stack.peek()));
        }

        KMeansProcessor2 kMeans = new KMeansProcessor2(2, 100, 42L);
        kMeans.fit(List.of(new Signal(List.of(1.0, 2.0)), new Signal(List.of(1.1, 1.9)),
                new Signal(List.of(8.0, 8.2)), new Signal(List.of(7.9, 8.1))));
        System.out.println("K-Means groups   ->  " + Arrays.toString(kMeans.getLabels()));
        kMeans.getCentroids().forEach(c -> System.out.println("K-Means centroid ->  " + Arrays.toString(c)));
    }

    private static String text(Object result) {
        return result instanceof Signal signal ? signal.getValues().toString() : String.valueOf(result);
    }
}
