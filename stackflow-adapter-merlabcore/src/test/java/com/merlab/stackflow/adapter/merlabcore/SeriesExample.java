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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.domain.ml.AlgorithmOutcome;
import com.merlab.stackflow.domain.ml.AlgorithmRun;
import com.merlab.stackflow.domain.ml.AlgorithmRun.Action;
import java.util.List;
import java.util.Map;

/**
 * Predicts the next values of a series, the way the REST does it (E12). To start in the IDE: Run File.
 */
public final class SeriesExample {

    private static final String ML = "com.merlab.signals.ml.";
    private static final String PRICES = "[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final MerLabCoreAdapter MERLAB_CORE = new MerLabCoreAdapter();

    private SeriesExample() {
    }

    public static void main(String[] args) {
        System.out.println("Prices: " + PRICES + "\n\nThe next 3 with ARIMA(1,1,0)");
        show(ML + "Arima110Processor", null, "{}", action("fit", "{'series':" + PRICES + "}"),
                action("forecast", "{'horizon':3}"));
        System.out.println("\nA trend with a season of 4 values: 10 13 11 8, 12 15 13 10, 14 17 15 12; the next 4");
        show(ML + "ProphetStyleProcessor", null, "{'seasonalPeriod':4,'fourierOrder':1,'regularization':0.001}",
                action("fit", "{'series':[10,13,11,8,12,15,13,10,14,17,15,12]}"), action("forecast", "{'horizon':4}"));
        System.out.println("\nOnly the rises from one price to the next");
        show(ML + "Conv1DProcessor", null, "{'kernel':[-1,1],'bias':0,'stride':1,'activation':'RELU'}",
                action("apply", "{'input':" + PRICES + "}"));
    }

    private static Action action(String name, String data) {
        return Action.of(name, json(data));
    }

    private static void show(String algorithm, String create, String params, Action... actions) {
        AlgorithmOutcome outcome = MERLAB_CORE.runAlgorithm(
                new AlgorithmRun(algorithm, create, json(params), List.of(actions)));
        outcome.results().forEach(result -> System.out.printf("  %-14s %s%n", result.name(),
                result.errors() == null ? result.value() : "errors " + result.errors()));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> json(String text) {
        try {
            return text == null ? null : JSON.readValue(text.replace('\'', '"'), Map.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(text, e);
        }
    }
}
