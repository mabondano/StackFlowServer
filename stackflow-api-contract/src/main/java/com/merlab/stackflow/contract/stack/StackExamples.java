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
package com.merlab.stackflow.contract.stack;

/**
 * Real JSON examples of {@code /stack} (E2.5), for the OpenAPI documentation ({@code @ExampleObject}) and for clients.
 * {@code StackExamplesTest} reads each one into its DTO; {@code StackResourceTest} sends the requests to the server and
 * compares the answers.
 */
public final class StackExamples {

    /** {@code POST /stack/evaluate}: two signals by name. */
    public static final String EVALUATE_VARIABLES = """
            {"expression":"a b + mean",
             "variables":{"a":{"type":"SIGNAL","value":[1,2,3,4]},"b":{"type":"SIGNAL","value":[10,20,30,40]}}}""";

    /** {@code POST /stack/evaluate}: one whole sine wave in 8 values: size, amplitude, waves, phase, percent (0 or 1). */
    public static final String EVALUATE_SINE = """
            {"expression":"8 1 1 0 0 gsinall"}""";

    /** {@code POST /stack/evaluate}: smooths prices; the window comes from the expression. */
    public static final String EVALUATE_PRICES = """
            {"expression":"3 movavg",
             "inputs":[{"type":"SIGNAL","value":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3],"meta":{"unit":"EUR"}}]}""";

    /** {@code POST /stack/evaluate}: a fast mean minus a slow one; above 0 the prices go up. The same works in a stream. */
    public static final String EVALUATE_DUP = """
            {"expression":"dup fast movavg swap slow movavg -",
             "inputs":[{"type":"SIGNAL","value":[10,10,10,10,12,14]}],
             "variables":{"fast":{"type":"SCALAR","value":2},"slow":{"type":"SCALAR","value":4}}}""";

    /** 200, answer to {@link #EVALUATE_DUP}. */
    public static final String RESULT_DUP = """
            {"stack":[{"type":"SIGNAL","value":[0.0,0.0,0.0,0.0,0.5,1.5]}]}""";

    /** {@code POST /stack/evaluate}: the RSI of the last prices, from 0 (only down) to 100 (only up). */
    public static final String EVALUATE_RSI = """
            {"expression":"deriv dup days movavg swap abs days movavg 1e-12 + / 50 * 50 + last",
             "inputs":[{"type":"SIGNAL","value":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}],
             "variables":{"days":{"type":"SCALAR","value":5}}}""";

    /** {@code POST /stack/evaluate}: the numbers of two charts. */
    public static final String EVALUATE_PLOT = """
            {"expression":"'Prices' prices plot 'Smoothed' prices 3 movavg plot",
             "variables":{"prices":{"type":"SIGNAL","value":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}}}""";

    /** {@code POST /stack/evaluate}: the title becomes the name of the stored signal. */
    public static final String EVALUATE_SAVE = """
            {"expression":"'Smoothed prices' prices 3 movavg plot save mean",
             "variables":{"prices":{"type":"SIGNAL","value":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]}}}""";

    /** {@code POST /stack/evaluate}: a spectrum, as {@code [re, im]} pairs. */
    public static final String EVALUATE_FFT = """
            {"expression":"fft","inputs":[{"type":"SIGNAL","value":[1,0,0,0]}]}""";

    /** 200, answer to {@link #EVALUATE_VARIABLES}. */
    public static final String RESULT_VARIABLES = """
            {"stack":[{"type":"SCALAR","value":27.5}]}""";

    /** 200, answer to {@link #EVALUATE_FFT}. */
    public static final String RESULT_FFT = """
            {"stack":[{"type":"COMPLEX_VECTOR","value":[[1.0,0.0],[1.0,0.0],[1.0,0.0],[1.0,0.0]]}]}""";

    /** 400: a token that does not exist. */
    public static final String ERROR_EXPRESSION = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48",
             "details":[{"field":"expression","message":"Token 3, plus is no operation, variable or number"}]}""";

    /** 404: a reference to stored data that does not exist, or belongs to another user. */
    public static final String ERROR_REFERENCE = """
            {"code":"NOT_FOUND","status":404,"message":"Signal not found: 12",
             "correlationId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","details":[]}""";

    /** 201 of {@code POST /stack/sessions}. */
    public static final String SESSION_EMPTY = """
            {"id":"2f8c1b7e-5d3a-4e90-a6c4-71d0e9b35f12","depth":0,"maxDepth":256,"expiresAt":"2026-12-11T18:30:00Z"}""";

    /** {@code POST /stack/sessions/{id}/push}: a signal and, on top, the window for {@code movavg}. */
    public static final String PUSH = """
            {"elements":[{"type":"SIGNAL","value":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]},
             {"type":"SCALAR","value":3}]}""";

    /** 400 of {@code push}: the value does not fit the type. */
    public static final String ERROR_VALUE = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48",
             "details":[{"field":"elements[0].value","message":"SIGNAL: expected a list of numbers"}]}""";

    /** 200 after {@link #PUSH}. */
    public static final String SESSION_PUSHED = """
            {"id":"2f8c1b7e-5d3a-4e90-a6c4-71d0e9b35f12","depth":2,"maxDepth":256,"top":{"type":"SCALAR","value":3.0},
             "expiresAt":"2026-12-11T18:31:00Z"}""";

    /** {@code POST /stack/sessions/{id}/apply}. */
    public static final String APPLY = """
            {"token":"movavg"}""";

    /** 200 after {@link #APPLY}, rounded. */
    public static final String SESSION_APPLIED = """
            {"id":"2f8c1b7e-5d3a-4e90-a6c4-71d0e9b35f12","depth":1,"maxDepth":256,
             "top":{"type":"SIGNAL","value":[101.2,101.9,102.17,102.7,103.43,103.97,104.43,105.17]},
             "expiresAt":"2026-12-11T18:32:00Z"}""";

    /** 200 of {@code GET /stack/sessions/{id}/snapshot}. */
    public static final String SNAPSHOT = """
            {"sessionId":"2f8c1b7e-5d3a-4e90-a6c4-71d0e9b35f12",
             "elements":[{"type":"SIGNAL","value":[101.2,101.9,103.4,102.8,104.1,105.0,104.2,106.3]},
              {"type":"SCALAR","value":3.0}],"takenAt":"2026-12-11T18:01:30Z"}""";

    /** 400 of {@code apply}: there is no such operation. */
    public static final String ERROR_TOKEN = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48",
             "details":[{"field":"token","message":"there is no operation smooth"}]}""";

    /** 409 of {@code apply}: the stack holds too few elements. */
    public static final String ERROR_TOO_FEW = """
            {"code":"CONFLICT","status":409,"message":"movavg: needs 2 elements, the stack has 1",
             "correlationId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","details":[]}""";

    /** 409 of {@code pop}. */
    public static final String ERROR_EMPTY = """
            {"code":"CONFLICT","status":409,"message":"The stack is empty",
             "correlationId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","details":[]}""";

    /** 409 of {@code push}. */
    public static final String ERROR_FULL = """
            {"code":"CONFLICT","status":409,"message":"The stack may hold at most 256 elements",
             "correlationId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","details":[]}""";

    /** 409 of {@code POST /stack/sessions}. */
    public static final String ERROR_TOO_MANY_SESSIONS = """
            {"code":"CONFLICT","status":409,"message":"You have 10 stack sessions, the most allowed; delete one first",
             "correlationId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","details":[]}""";

    /** 404. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Stack session not found: 2f8c1b7e-5d3a-4e90-a6c4-71d0e9b35f12",
             "correlationId":"0c7d52e1-9a34-4f6b-8e20-b1f7c93a5d48","details":[]}""";

    private StackExamples() {
    }
}
