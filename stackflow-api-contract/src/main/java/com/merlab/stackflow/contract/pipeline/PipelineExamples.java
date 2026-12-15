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
package com.merlab.stackflow.contract.pipeline;

/**
 * Real JSON examples of {@code /projects/{id}/pipeline} (GSM2.4), for the OpenAPI documentation and for clients. Every
 * program here can be saved as it is.
 */
public final class PipelineExamples {

    /** {@code PUT}: the spectrum of a voice; the cut-off frequency comes from the configuration. */
    public static final String SAVE_VOICE = """
            {"steps":[{"kind":"RPN","operation":"norm"},
                      {"kind":"RPN","operation":"cutoff lpf"},
                      {"kind":"RPN","operation":"fft"}]}""";

    /** {@code PUT}: smooths prices; the window comes from the configuration, and the result is stored. */
    public static final String SAVE_PRICES = """
            {"steps":[{"kind":"RPN","operation":"window movavg"},
                      {"kind":"SAVE","operation":"signal:EURUSD smoothed"}]}""";

    /** {@code PUT}: groups the rows of a dataset. */
    public static final String SAVE_CLUSTERS = """
            {"steps":[{"kind":"ALGORITHM","operation":"com.merlab.signals.ml.KMeansProcessor2",
                       "params":{"params":{"k":"$k","maxIters":100,"seed":42},
                                 "actions":[{"name":"fit","data":{"inputs":"$stack.inputs"}}],
                                 "output":"state.labels"}}]}""";

    /** {@code PUT}: an empty program. */
    public static final String SAVE_EMPTY = """
            {"steps":[]}""";

    /** The version in use, as in the answer of {@code GET} and {@code PUT}. */
    public static final String PIPELINE = """
            {"projectId":4,"version":3,"current":true,
             "steps":[{"kind":"RPN","operation":"norm"},
                      {"kind":"RPN","operation":"cutoff lpf"},
                      {"kind":"RPN","operation":"fft"}],
             "createdBy":1,"createdAt":"2026-12-15T12:00:00Z"}""";

    /** {@code GET} of a project whose pipeline was never saved. */
    public static final String EMPTY = """
            {"projectId":4,"steps":[]}""";

    /** {@code GET …/versions}: after going back from version 2 to 1. */
    public static final String VERSIONS = """
            {"items":[{"projectId":4,"version":2,"current":false,
                       "steps":[{"kind":"RPN","operation":"norm"},{"kind":"RPN","operation":"fft"}],
                       "createdBy":1,"createdAt":"2026-12-15T12:10:00Z"},
                      {"projectId":4,"version":1,"current":true,
                       "steps":[{"kind":"RPN","operation":"fft"}],
                       "createdBy":1,"createdAt":"2026-12-15T12:00:00Z"}],
             "total":2,"offset":0,"limit":50}""";

    /** {@code PUT …/current-version}: back to the first version. */
    public static final String USE_VERSION = """
            {"version":1}""";

    /** Answer of {@code PUT …/current-version}. */
    public static final String CURRENT_VERSION = """
            {"projectId":4,"version":1}""";

    /** 400: two steps are wrong. */
    public static final String ERROR_STEPS = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"7b1e9c52-3f80-4a6d-92e7-c05d8f4b1a36",
             "details":[{"field":"steps[0].operation","message":"there is no operation low-pass"},
                        {"field":"steps[2].operation","message":"the owner of the project has no signal:12"}]}""";

    /** 400: the pipeline has no such version. */
    public static final String ERROR_VERSION = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"d94c0a7e-6b25-4f13-8e9a-2f7b3c5d1e80",
             "details":[{"field":"version","message":"the pipeline of project 4 has no version 9"}]}""";

    /** 403: a member wants to change the program. */
    public static final String ERROR_NOT_OWNER = """
            {"code":"FORBIDDEN","status":403,
             "message":"Only the owner or an ADMIN may change the pipeline of project 4",
             "correlationId":"1f6a3d8b-90c4-47e2-b5d1-8a3e7c2f9b64","details":[]}""";

    private PipelineExamples() {
    }
}
