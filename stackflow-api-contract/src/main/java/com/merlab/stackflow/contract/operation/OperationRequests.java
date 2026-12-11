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
package com.merlab.stackflow.contract.operation;

import java.util.List;

/**
 * Requests of {@code POST /operations/{token}/execute} that work as they are (E5), at least one for each RPN operation of
 * MerLabCore. {@code OperationExamplesFilter} puts them into the OpenAPI document; {@code swagger-examples.js} also writes
 * the token into the path when one is chosen in Swagger UI. {@code OperationParityTest} runs them all and compares the
 * answers with MerLabCore.
 */
public final class OperationRequests {

    /**
     * One request.
     *
     * @param name    the token; a second example of the same operation adds a word after a space
     * @param summary what it calculates, for the list in Swagger UI
     * @param body    the JSON text
     */
    public record Request(String name, String summary, String body) {

        /** The operation for the path. */
        public String token() {
            return name.split(" ")[0];
        }
    }

    private static final String PRICES = "{\"type\":\"SIGNAL\",\"value\":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}";

    private static final String SHORT = inputs("{\"type\":\"SIGNAL\",\"value\":[1,2,3,4]}",
            "{\"type\":\"SIGNAL\",\"value\":[10,20]}");

    /** All of them, in the order of Swagger UI; the first one fits the token that the path starts with. */
    public static final List<Request> ALL = List.of(
            new Request("fft", "Spectrum of a signal", OperationExamples.EXECUTE_FFT),
            // E5.1
            new Request("+", "Add two signals", OperationExamples.EXECUTE_PLUS),
            new Request("-", "What two sensors differ", inputs("{\"type\":\"SIGNAL\",\"value\":[20.1,20.4,21.0,21.3]}",
                    "{\"type\":\"SIGNAL\",\"value\":[20.0,20.5,20.8,21.0]}")),
            new Request("*", "Fade a signal out, value by value", inputs("{\"type\":\"SIGNAL\",\"value\":[4,4,4,4]}",
                    "{\"type\":\"SIGNAL\",\"value\":[1,0.75,0.5,0.25]}")),
            new Request("* number", "Multiply a signal by a number", inputs(PRICES, number(1.19))),
            new Request("/", "Ratio of two prices", inputs("{\"type\":\"SIGNAL\",\"value\":[50,51,54,52]}",
                    "{\"type\":\"SIGNAL\",\"value\":[100,102,100,104]}")),
            // E5.2
            new Request("+pwz", "Add a short signal; the rest counts as zeros", SHORT),
            new Request("+ pad", "The same with +, chosen in params", with(SHORT, "\"alignment\":\"PAD_WITH_ZEROS\"")),
            new Request("- pad", "Subtract a short signal", with(SHORT, "\"alignment\":\"PAD_WITH_ZEROS\"")),
            new Request("* variant", "The other class of MerLabCore for *",
                    with(OperationExamples.EXECUTE_PLUS, "\"variant\":\"MultiplyOpSignalOnlyAlternative\"")),
            // E5.3
            new Request("norm", "Bring prices to the range 0 to 1", inputs(PRICES)),
            new Request("scale", "Percent to fraction: divide by 100 (true = divide)",
                    inputs("{\"type\":\"SIGNAL\",\"value\":[12,55,100]}", number(100), text("true"))),
            new Request("clamp", "Cut off everything below 0 and above 1",
                    inputs("{\"type\":\"SIGNAL\",\"value\":[-0.4,0.2,1.7,0.9]}", number(0), number(1))),
            new Request("blend", "Mix two signals, weight 0.25",
                    inputs("{\"type\":\"SIGNAL\",\"value\":[1,1,1,1]}", "{\"type\":\"SIGNAL\",\"value\":[5,6,7,8]}", number(0.25))),
            // E5.4
            new Request("dec", "Keep every second value", inputs(PRICES, number(2))),
            new Request("ip", "Four times as many values, in between",
                    inputs("{\"type\":\"SIGNAL\",\"value\":[0,10,20]}", number(4))),
            // E5.5
            new Request("deriv", "From positions to steps", inputs("{\"type\":\"SIGNAL\",\"value\":[0,1,3,6,10]}")),
            new Request("intg", "Running total of daily sales", inputs("{\"type\":\"SIGNAL\",\"value\":[12,8,15,5]}")),
            // E5.6
            new Request("conv", "Find edges with the kernel 1, 0, -1",
                    inputs("{\"type\":\"SIGNAL\",\"value\":[0,0,5,5,5,0,0]}", "{\"type\":\"SIGNAL\",\"value\":[1,0,-1]}")),
            new Request("convR", "The same with the kernel turned around",
                    inputs("{\"type\":\"SIGNAL\",\"value\":[0,0,5,5,5,0,0]}", "{\"type\":\"SIGNAL\",\"value\":[1,0,-1]}")),
            new Request("convRS", "Kernel turned around, in steps of 2",
                    inputs("{\"type\":\"SIGNAL\",\"value\":[0,0,5,5,5,0,0]}", "{\"type\":\"SIGNAL\",\"value\":[1,0,-1]}", number(2))),
            // E5.7
            new Request("lpf", "Low-pass filter; the factor is between 0 and 1", inputs(PRICES, number(0.3))),
            new Request("hpf", "High-pass filter; the factor is between 0 and 1", inputs(PRICES, number(0.9))),
            new Request("bpf", "Band-pass filter: low-pass and high-pass factor",
                    inputs(PRICES, number(0.3), number(0.9))),
            // E5.8
            new Request("fft wave", "Two waves in eight values: the peaks are at 2 and 6",
                    inputs("{\"type\":\"SIGNAL\",\"value\":[0,1,0,-1,0,1,0,-1]}")),
            new Request("acor", "Does the signal repeat after 4 values?",
                    inputs("{\"type\":\"SIGNAL\",\"value\":[0,1,0,-1,0,1,0,-1]}", number(4))),
            // E5.9
            new Request("movavg", "Moving average of three prices", OperationExamples.EXECUTE_MOVAVG),
            new Request("wma", "Weighted average: the newest price counts most",
                    inputs(PRICES, "{\"type\":\"VECTOR\",\"value\":[0.2,0.3,0.5]}")),
            new Request("gsmooth", "Gaussian smoothing, sigma 1", inputs(PRICES, number(1))),
            // E5.10
            new Request("mean", "Average price", inputs(PRICES)),
            new Request("median", "Middle price", inputs(PRICES)),
            new Request("min", "Lowest price", inputs(PRICES)),
            new Request("max", "Highest price", inputs(PRICES)),
            new Request("range", "Highest minus lowest price", inputs(PRICES)),
            // E5.11
            new Request("var", "Variance of prices", inputs(PRICES)),
            new Request("std", "Standard deviation of prices", inputs(PRICES)),
            new Request("skew", "Are there more low or more high prices?", inputs(PRICES)),
            new Request("kurt", "How strong are the outliers?", inputs(PRICES)),
            // E5.12
            new Request("zcr", "How often does the signal change its sign?",
                    inputs("{\"type\":\"SIGNAL\",\"value\":[1,-2,3,1,-1,2]}")),
            new Request("lqr", "Share of prices above 104", inputs(PRICES, number(104))),
            // E5.13
            new Request("gsin", "A ready-made sine wave", inputs()),
            new Request("gsinall", "Sine wave: size, amplitude, waves, phase, percent or not",
                    inputs(number(8), number(1), number(1), number(0), text("false"))),
            new Request("gnorm", "Random numbers around 0", inputs()),
            new Request("gnormall", "Random numbers: how many, mean, deviation",
                    inputs(number(10), number(100), number(5))),
            // E5.14
            new Request("plot", "Title and values for a chart; the client draws it", inputs(text("Prices"), PRICES)),
            // E5.15
            new Request("save", "Store a signal in the database; name and unit are stored with it",
                    "{\"inputs\":[{\"type\":\"SIGNAL\",\"value\":[21.4,21.9,22.3,22.1],\"meta\":"
                    + "{\"name\":\"Room temperature\",\"unit\":\"C\"}}]}")
    );

    private OperationRequests() {
    }

    private static String inputs(String... elements) {
        return "{\"inputs\":[" + String.join(",", elements) + "]}";
    }

    private static String with(String request, String params) {
        return request.substring(0, request.length() - 1) + ",\"params\":{" + params + "}}";
    }

    private static String text(String value) {
        return "{\"type\":\"TEXT\",\"value\":\"" + value + "\"}";
    }

    private static String number(double value) {
        return "{\"type\":\"SCALAR\",\"value\":" + value + "}";
    }
}
