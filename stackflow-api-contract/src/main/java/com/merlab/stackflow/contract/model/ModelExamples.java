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

/** Ready-to-run examples for Swagger UI of {@code /models} (H1.2). */
public final class ModelExamples {

    /** Body of {@code POST /models}: an algorithm of MerLabCore. */
    public static final String CREATE = """
            {"name":"EURUSD regimes","description":"Quiet, rising and falling hours","origin":"MERLABCORE",
             "algorithm":"com.merlab.signals.ml.KMeansProcessor2"}""";

    /** Body of {@code POST /models}: to train on the Mac mini. */
    public static final String CREATE_MODELFORGE = """
            {"name":"Voice of the assistant","origin":"MODELFORGE","algorithm":"lora"}""";

    /** Body of {@code PUT /models/{id}}. */
    public static final String UPDATE = """
            {"name":"EURUSD regimes, hourly","description":"Quiet, rising and falling hours","origin":"MERLABCORE",
             "algorithm":"com.merlab.signals.ml.KMeansProcessor2"}""";

    /** A new model: it cannot predict yet. */
    public static final String CREATED = """
            {"id":2,"name":"EURUSD regimes","description":"Quiet, rising and falling hours","origin":"MERLABCORE",
             "algorithm":"com.merlab.signals.ml.KMeansProcessor2","status":"CREATED","createdAt":"2026-12-16T12:00:00Z"}""";

    /** Answer of {@code GET /models}. */
    public static final String LIST = "[" + CREATED + "]";

    /** Body of {@code POST /models/{id}/files}; the file comes from {@code POST /files}. */
    public static final String ATTACH = """
            {"fileId":"7","format":"json"}""";

    /** One file of a model. */
    public static final String FILE = """
            {"id":11,"modelId":2,"format":"json","fileId":"7","sizeBytes":5120,"createdAt":"2026-12-16T12:05:00Z"}""";

    /** Answer of {@code GET /models/{id}/files}. */
    public static final String FILES = "[" + FILE + "]";

    /** 400: unknown algorithm. */
    public static final String ERROR_ALGORITHM = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"5e1c8a72-0b6d-4f39-a4c7-92d3e8b1f064",
             "details":[{"field":"algorithm","message":"MerLabCore has no algorithm kmeans; see GET /ml/algorithms"}]}""";

    /** 400: the file does not exist, or it belongs to somebody else. */
    public static final String ERROR_FILE = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"a90f4d13-7c25-4be8-8d61-3b7e0c5f9a42",
             "details":[{"field":"fileId","message":"you have no file 42"}]}""";

    /** 404: unknown id, or the model of another user. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Model not found: 42",
             "correlationId":"d27b6e58-1f94-4a03-b5cd-6e80a3f7c219","details":[]}""";

    /** 404: the model has no such file. */
    public static final String ERROR_NO_SUCH_FILE = """
            {"code":"NOT_FOUND","status":404,"message":"Model 2 has no file 42",
             "correlationId":"38c5f0a9-e641-4d7b-92f8-1a4d7b6c0e35","details":[]}""";

    /** 409: the origin is another one. */
    public static final String ERROR_ORIGIN = """
            {"code":"CONFLICT","status":409,"message":"The origin of model 2 is MERLABCORE and cannot change",
             "correlationId":"f4a82d67-5b30-4c91-8e17-c09d6b3e5f28","details":[]}""";

    private ModelExamples() {
    }
}
