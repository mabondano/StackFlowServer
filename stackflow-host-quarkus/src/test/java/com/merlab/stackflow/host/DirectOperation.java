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
package com.merlab.stackflow.host;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.signals.core.Complex;
import com.merlab.signals.core.Signal;
import com.merlab.signals.math.AlignmentPolicy;
import com.merlab.signals.rpn.RPNEngine;
import com.merlab.signals.rpn.RPNOperation;
import com.merlab.signals.rpn.RPNOperationProfiles;
import com.merlab.signals.rpn.RPNStack;
import com.merlab.stackflow.contract.operation.OperationRequests;
import java.util.List;

/**
 * The same calculation as {@code POST /operations/{token}/execute}, but with the RPN engine of MerLabCore called directly
 * and nothing of StackFlow (common check of E5).
 */
final class DirectOperation {

    private static final ObjectMapper JSON = new ObjectMapper();

    private DirectOperation() {
    }

    /** The result in the form of the JSON answer: a number, a list of numbers or a list of {@code [re, im]}. */
    static Object run(OperationRequests.Request request) {
        RPNEngine engine = new RPNEngine();
        RPNOperationProfiles.registerGeneral(engine);
        RPNStack stack = new RPNStack();
        body(request).get("inputs").forEach(input -> stack.push(value(input)));
        JsonNode params = body(request).path("params");
        if (params.has("variant")) {
            engine.register(request.token(), variant(params.get("variant").asText()));
        }
        if (request.token().equals("plot")) { // PlotOp would open a window; what it returns is its signal
            return ((Signal) stack.peek()).getValues();
        }
        Object result = engine.execute(request.token(), stack,
                AlignmentPolicy.valueOf(params.path("alignment").asText("REQUIRE_EQUAL")));
        if (result instanceof Signal signal) {
            return signal.getValues();
        }
        if (result instanceof List<?> spectrum) {
            return spectrum.stream().map(Complex.class::cast).map(one -> List.of(one.re, one.im)).toList();
        }
        return result;
    }

    private static RPNOperation variant(String name) {
        try {
            return (RPNOperation) Class.forName("com.merlab.signals.experimental.rpn." + name).getConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException(name, e);
        }
    }

    static JsonNode body(OperationRequests.Request request) {
        try {
            return JSON.readTree(request.body());
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(request.name(), e);
        }
    }

    /** What the server answered in {@code outputs[0].value}, with all digits. */
    static Object answer(String json) {
        try {
            JsonNode outputs = JSON.readTree(json).get("outputs");
            return JSON.treeToValue(outputs.get(outputs.size() - 1).get("value"), Object.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(json, e);
        }
    }

    private static Object value(JsonNode input) {
        JsonNode value = input.get("value");
        return switch (input.get("type").asText()) {
            case "SCALAR" -> value.asDouble();
            case "TEXT" -> List.of("true", "false").contains(value.asText()) ? (Object) Boolean.valueOf(value.asText())
                    : value.asText();
            default -> {
                Signal signal = new Signal();
                value.forEach(one -> signal.add(one.asDouble()));
                yield signal;
            }
        };
    }
}
