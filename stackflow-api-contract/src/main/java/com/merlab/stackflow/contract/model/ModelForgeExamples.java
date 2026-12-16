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
package com.merlab.stackflow.contract.model;

/** JSON examples of {@code /modelforge} for the OpenAPI document (H3.4). */
public final class ModelForgeExamples {

    /** The Mac mini answers. */
    public static final String STATUS_UP = """
            {"installed":true,"reachable":true,"version":"0.1.0","checkedAt":"2026-12-16T12:00:00Z"}""";

    /** The Mac mini is off. */
    public static final String STATUS_DOWN = """
            {"installed":true,"reachable":false,"message":"ModelForge cannot be reached",
             "checkedAt":"2026-12-16T12:00:00Z"}""";

    /** The usual server. */
    public static final String STATUS_NOT_INSTALLED = """
            {"installed":false,"reachable":false,"message":"This server was built without the profile modelforge",
             "checkedAt":"2026-12-16T12:00:00Z"}""";

    /** The models of the Mac mini. */
    public static final String MODELS = """
            [{"name":"text-to-sql","version":1,"task":"Questions to SQL","status":"READY","baseModel":"a small base model",
              "method":"LoRA","format":"safetensors","sizeBytes":1200000000,"trainedAt":"2026-12-10T18:00:00Z",
              "dataset":"text_to_sql_sample.jsonl","metrics":{"validSql":0.93},"usedBy":["PegasusRAG"],
              "notes":"First experiment"},
             {"name":"tiny-test","task":"Try out the training","status":"EXPERIMENT","metrics":{},"usedBy":[]}]""";

    /** 503: this server does not know ModelForge. */
    public static final String ERROR_NOT_INSTALLED = """
            {"code":"ENGINE_NOT_INSTALLED","status":503,"message":"Engine 'modelforge' is not installed",
             "correlationId":"1c8e5f20-7b3a-4d96-9e41-a5d0c7f28b63",
             "details":[{"field":"engine","message":"modelforge"}]}""";

    /** 503: the Mac mini is off, or a card is wrong. */
    public static final String ERROR_UNAVAILABLE = """
            {"code":"ENGINE_UNAVAILABLE","status":503,"message":"ModelForge cannot be reached",
             "correlationId":"e7d24b91-0c6f-4a58-b3d7-92f1a8c05e34",
             "details":[{"field":"engine","message":"modelforge"}]}""";

    /** 504: the Mac mini takes too long. */
    public static final String ERROR_TIMEOUT = """
            {"code":"UPSTREAM_TIMEOUT","status":504,"message":"ModelForge did not answer in time",
             "correlationId":"6a0f93d8-5e12-4c7b-8d49-b1e3f7a6c025","details":[]}""";

    private ModelForgeExamples() {
    }
}
