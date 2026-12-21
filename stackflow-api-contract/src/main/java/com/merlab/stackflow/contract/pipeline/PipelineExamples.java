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

    /** {@code PUT}: a Merlynix program (N2.2) that tells when a fast mean passes a slow one. */
    public static final String SAVE_MERLYNIX = """
            {"steps":[{"kind":"MERLYNIX","operation":"two_means","params":{"code":
              "pipeline two_means\\n\
                input: price\\n\
                param fast = 5\\n\
                param slow = 20\\n\
                diff = movavg(price, fast) - movavg(price, slow)\\n\
                output: last(diff)\\n\
                alert REVIEW \\"The fast mean goes above\\" when crosses_up(diff, 0)\\n\
                alert REVIEW \\"The fast mean goes below\\" when crosses_down(diff, 0)\\nend"}}]}""";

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

    /** {@code POST …/runs} for {@link #SAVE_VOICE}: a short signal written here. */
    public static final String RUN_VOICE = """
            {"config":{"cutoff":0.2},
             "stackSnapshot":[{"type":"SIGNAL","value":[0.0,0.7,1.0,0.7,0.0,-0.7,-1.0,-0.7],
                               "meta":{"sampleRate":8000}}]}""";

    /** {@code POST …/runs} for {@link #SAVE_PRICES}: the mean of three prices each time. */
    public static final String RUN_PRICES = """
            {"config":{"window":3},
             "stackSnapshot":[{"type":"SIGNAL","value":[1.0842,1.0851,1.0847,1.0863,1.0871,1.0866]}]}""";

    /** {@code POST …/runs} for {@link #SAVE_PRICES} in parts (G3.3): the overlap is the window less one. */
    public static final String RUN_PARTS = """
            {"config":{"window":3},"batch":{"chunkSize":4,"overlap":2,"parallelism":2},
             "stackSnapshot":[{"type":"SIGNAL","value":[1.0842,1.0851,1.0847,1.0863,1.0871,1.0866,1.0859,1.0868,
                                                        1.0874,1.0881]}]}""";

    /** {@code POST …/runs} for {@link #SAVE_CLUSTERS}: two groups of points. */
    public static final String RUN_CLUSTERS = """
            {"config":{"k":2},
             "stackSnapshot":[{"type":"DATASET","value":{"inputs":[[1.0,2.0],[1.1,1.9],[8.0,9.0],[8.2,9.1]],
                                                         "targets":[[0],[0],[1],[1]]}}]}""";

    /** {@code POST …/runs} for {@link #SAVE_MERLYNIX}: short means, so that a few prices are enough; the last one crosses. */
    public static final String RUN_MERLYNIX = """
            {"config":{"fast":2,"slow":4},
             "stackSnapshot":[{"type":"SIGNAL","value":[1.0881,1.0874,1.0868,1.0859,1.0851,1.0890]}]}""";

    /** {@code POST …/runs} of another version with stored data. */
    public static final String RUN_STORED = """
            {"version":1,"data":[{"ref":"signal:12","role":"input"}],"config":{"cutoff":0.2}}""";

    /** 202: the job of a run. */
    public static final String RUN_JOB = """
            {"jobId":"5e1f0a52-8c1b-4c57-9d0a-3c1f5f0f2b11","type":"ML_PIPELINE","status":"PENDING",
             "createdAt":"2026-12-15T12:00:00Z","correlationId":"c27f5b1e-4a90-4d3c-8b6e-91d0f7a2e358"}""";

    /** 400: a program with {@code norm} and {@code fft} cannot run in parts. */
    public static final String ERROR_BATCH = """
            {"code":"VALIDATION_FAILED","status":400,
             "message":"This pipeline cannot run in parts: steps[0].operation norm needs the whole signal",
             "correlationId":"c27f5b1e-4a90-4d3c-8b6e-91d0f7a2e358",
             "details":[{"field":"steps[0].operation","message":"norm needs the whole signal"},
                        {"field":"steps[2].operation","message":"fft needs the whole signal"}]}""";

    /** 409: a name of the configuration and the data are missing. */
    public static final String ERROR_MISSING = """
            {"code":"CONFLICT","status":409,
             "message":"The pipeline of project 4 cannot run; missing: config.cutoff, data",
             "correlationId":"c27f5b1e-4a90-4d3c-8b6e-91d0f7a2e358",
             "details":[{"field":"config.cutoff","message":"the program uses this name"},
                        {"field":"data","message":"the first operation needs more on the stack"}]}""";

    /** {@code POST …/trace}: two means of prices and their difference. */
    public static final String TRACE = """
            {"steps":[{"kind":"RPN","operation":"dup 2 movavg"},
                      {"kind":"RPN","operation":"swap window movavg"},
                      {"kind":"RPN","operation":"- last"}],
             "config":{"window":3},
             "stackSnapshot":[{"type":"SIGNAL","value":[1,2,3,4,5,9]}]}""";

    /** The answer to a trace whose second step cannot be done. */
    public static final String TRACE_RESULT = """
            {"start":[{"type":"SIGNAL","value":[1,-2,3]}],
             "steps":[{"index":0,"kind":"RPN","operation":"abs","stack":[{"type":"SIGNAL","value":[1,2,3]}]},
                      {"index":1,"kind":"RPN","operation":"drop drop","message":"drop needs something on the stack"}]}""";

    private PipelineExamples() {
    }
}
