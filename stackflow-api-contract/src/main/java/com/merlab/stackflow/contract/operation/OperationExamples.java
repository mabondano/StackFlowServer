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

/**
 * Real JSON examples of {@code /operations} (E3.2), for the OpenAPI documentation ({@code @ExampleObject}) and for
 * clients. {@code OperationExamplesTest} reads each one into its DTO; {@code OperationResourceTest} compares them with
 * the answers of the server.
 */
public final class OperationExamples {

    /** 200 of {@code GET /operations/fft}. */
    public static final String FFT = """
            {"token":"fft","name":"fft","category":"Transform","arity":1,
             "description":"Computes the FFT of a signal (radix-2).","example":"sig1 fft","source":"MERLABCORE_RPN",
             "sideEffects":false}""";

    /** 200 of {@code GET /operations?q=filter&source=MERLABCORE_RPN&limit=2}. */
    public static final String PAGE = """
            {"items":[{"token":"lpf","name":"lpf","category":"Filter","arity":2,
               "description":"Applies a low-pass filter to a signal.","example":"sig1 cutoff lpf",
               "source":"MERLABCORE_RPN","sideEffects":false},
              {"token":"hpf","name":"hpf","category":"Filter","arity":2,
               "description":"Applies a high-pass filter to a signal.","example":"sig1 cutoff hpf",
               "source":"MERLABCORE_RPN","sideEffects":false}],
             "total":6,"offset":0,"limit":2}""";

    /** 400: an unknown source. */
    public static final String ERROR_SOURCE = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"7e41c0b9-28d5-4a17-9f63-c5d8a2e6b104",
             "details":[{"field":"source",
               "message":"must be one of MERLABCORE_RPN, MERLABCORE_ALGORITHM, PLUGIN, MERLYNIX"}]}""";

    /** 404. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Operation not found: smooth",
             "correlationId":"7e41c0b9-28d5-4a17-9f63-c5d8a2e6b104","details":[]}""";

    private OperationExamples() {
    }
}
