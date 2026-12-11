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
package com.merlab.stackflow.contract.ml;

/**
 * Real JSON examples of {@code /ml} (E4.3), for the OpenAPI documentation ({@code @ExampleObject}) and for clients.
 * {@code MlExamplesTest} reads each one into its DTO; {@code AlgorithmResourceTest} compares the catalog ones with the
 * answers of the server.
 */
public final class MlExamples {

    /** 200 of {@code GET /ml/algorithms/com.merlab.signals.ml.KMeansProcessor2}. */
    public static final String K_MEANS = """
            {"id":"com.merlab.signals.ml.KMeansProcessor2","aliases":[],"displayName":"KMeansProcessor2",
             "category":"ml","description":"MerLabCore ml component: KMeansProcessor2","status":"IMPLEMENTED",
             "parameters":[],"executable":true,
             "create":[{"name":"new","params":[{"name":"k","type":"integer"},{"name":"maxIters","type":"integer"},
               {"name":"seed","type":"integer"}]}],
             "actions":[{"name":"fit","data":[{"name":"inputs","type":"list of signals"}]}]}""";

    /** 200 of {@code GET /ml/algorithms?q=kmeans&limit=1}. */
    public static final String ALGORITHMS = """
            {"items":[{"id":"com.merlab.signals.ml.KMeansProcessor2","aliases":[],"displayName":"KMeansProcessor2",
               "category":"ml","description":"MerLabCore ml component: KMeansProcessor2","status":"IMPLEMENTED",
               "parameters":[],"executable":true}],
             "total":1,"offset":0,"limit":1}""";

    /** 200 of {@code GET /ml/examples?q=kmeans&limit=1}. */
    public static final String EXAMPLES = """
            {"items":[{"key":"KMeans","category":"Clustering",
               "description":"K-Means clustering with centroids"}],
             "total":1,"offset":0,"limit":1}""";

    /** 200 of {@code POST /ml/examples/KMeans/runs?mode=sync}, shortened. */
    public static final String RUN = """
            {"success":true,"consoleOutput":"Centroids: ...",
             "chartHtml":"<html><head><script src=\\"https://cdn.plot.ly/plotly-2.35.2.min.js\\">..."}""";

    /** Body of {@code POST /ml/algorithms/com.merlab.signals.ml.KMeansProcessor2/runs}. */
    public static final String RUN_K_MEANS = """
            {"params":{"k":2,"maxIters":100,"seed":42},
             "actions":[{"name":"fit","data":{"inputs":[[1.0,2.0],[1.1,1.9],[8.0,9.0],[8.2,9.1]]}}],
             "mode":"sync"}""";

    /** 200 of {@link #RUN_K_MEANS}: the groups and their centers. */
    public static final String RESULT_K_MEANS = """
            {"success":true,"results":[{"name":"fit"}],
             "state":{"centroids":[[8.1,9.05],[1.05,1.95]],"labels":[1,1,0,0]}}""";

    /** 202 of {@code POST /ml/algorithms/{id}/runs} with {@code "mode":"async"}. */
    public static final String ALGORITHM_JOB = """
            {"jobId":"0b8f6a1e-5c1d-4d0e-9a37-8e2f4c6d1b90","type":"ML_ALGORITHM","status":"PENDING",
             "createdAt":"2026-12-11T09:30:00Z","correlationId":"7e41c0b9-28d5-4a17-9f63-c5d8a2e6b104"}""";

    /** 400: a value of {@link #RUN_K_MEANS} is missing. */
    public static final String ERROR_INPUT = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"7e41c0b9-28d5-4a17-9f63-c5d8a2e6b104",
             "details":[{"field":"params","message":"needs [k, maxIters, seed], got [k, seed]"}]}""";

    /** 409. */
    public static final String ERROR_FORMULA = """
            {"code":"ALGORITHM_NOT_EXECUTABLE","status":409,
             "message":"GeneticAlgorithmProcessor needs a formula, which is not possible yet",
             "correlationId":"7e41c0b9-28d5-4a17-9f63-c5d8a2e6b104","details":[]}""";

    /** 422: MerLabCore cannot calculate with the values. */
    public static final String ERROR_VALUES = """
            {"code":"UNPROCESSABLE_RESULT","status":422,"message":"actions[0]: k must not exceed sample count",
             "correlationId":"7e41c0b9-28d5-4a17-9f63-c5d8a2e6b104","details":[]}""";

    /** 202 of {@code POST /ml/examples/KMeans/runs}. */
    public static final String RUN_JOB = """
            {"jobId":"0b8f6a1e-5c1d-4d0e-9a37-8e2f4c6d1b90","type":"ML_EXAMPLE","status":"PENDING",
             "createdAt":"2026-12-11T09:30:00Z","correlationId":"7e41c0b9-28d5-4a17-9f63-c5d8a2e6b104"}""";

    /** 404. */
    public static final String ERROR_ALGORITHM = """
            {"code":"NOT_FOUND","status":404,"message":"Algorithm not found: smooth",
             "correlationId":"7e41c0b9-28d5-4a17-9f63-c5d8a2e6b104","details":[]}""";

    /** 404. */
    public static final String ERROR_EXAMPLE = """
            {"code":"NOT_FOUND","status":404,"message":"Example not found: smooth",
             "correlationId":"7e41c0b9-28d5-4a17-9f63-c5d8a2e6b104","details":[]}""";

    /** 409: it would open a window on the server. */
    public static final String ERROR_WINDOW = """
            {"code":"ALGORITHM_NOT_EXECUTABLE","status":409,
             "message":"MLPReg1 opens a window, which nobody would see on a server; run it in the IDE",
             "correlationId":"7e41c0b9-28d5-4a17-9f63-c5d8a2e6b104","details":[]}""";

    /** 422: the demo itself fails. */
    public static final String ERROR_FAILED = """
            {"code":"UNPROCESSABLE_RESULT","status":422,
             "message":"The demo RealDataHTTP failed: it gives no reason",
             "correlationId":"7e41c0b9-28d5-4a17-9f63-c5d8a2e6b104","details":[]}""";

    private MlExamples() {
    }
}
