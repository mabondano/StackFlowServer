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
            {"name":"Flowers","description":"The kind of a flower by the size of its petals","origin":"MERLABCORE",
             "algorithm":"com.merlab.signals.ml.RandomForestProcessor"}""";

    /** Body of {@code POST /models}: to train on the Mac mini. */
    public static final String CREATE_MODELFORGE = """
            {"name":"Voice of the assistant","origin":"MODELFORGE","algorithm":"lora"}""";

    /** Body of {@code PUT /models/{id}}. */
    public static final String UPDATE = """
            {"name":"Kinds of flowers","description":"The kind of a flower by the size of its petals","origin":"MERLABCORE",
             "algorithm":"com.merlab.signals.ml.RandomForestProcessor"}""";

    /** A new model: it cannot predict yet. */
    public static final String CREATED = """
            {"id":2,"name":"Flowers","description":"The kind of a flower by the size of its petals","origin":"MERLABCORE",
             "algorithm":"com.merlab.signals.ml.RandomForestProcessor","status":"CREATED","createdAt":"2026-12-16T12:00:00Z"}""";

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

    /** The same model after its training. */
    public static final String READY = """
            {"id":2,"name":"Flowers","description":"The kind of a flower by the size of its petals","origin":"MERLABCORE",
             "algorithm":"com.merlab.signals.ml.RandomForestProcessor","status":"READY","version":1,
             "createdAt":"2026-12-16T12:00:00Z"}""";

    /** Body of {@code POST /models/{id}/train}: many trees that vote. */
    public static final String TRAIN = """
            {"datasetRef":"dataset:3",
             "params":{
               "params":{"treeCount":15,"maxDepth":3,"minSamplesSplit":2,"seed":42},
               "actions":[{"name":"train","data":{"data":"$stack","epochs":1,"learningRate":0.1}}],
               "predict":{"name":"predict","data":{"features":"$stack"}}}}""";

    /** 202 of {@code POST /models/{id}/train}. */
    public static final String TRAIN_JOB = """
            {"jobId":"6d2f9b40-71c8-4e5a-b3d6-0a9e58c7f412","type":"ML_ALGORITHM","status":"PENDING",
             "createdAt":"2026-12-16T12:10:00Z","correlationId":"b81e4c07-5f3a-4d92-8c60-e7a1d2f9b354"}""";

    /** Body of {@code POST /models/{id}/predict}: the petals of two flowers, length and width in centimetres. */
    public static final String PREDICT = """
            {"inputs":[{"type":"VECTOR","value":[1.5,0.3]},{"type":"VECTOR","value":[5.8,2.2]}]}""";

    /** Its answer: the first one is of kind 0, the second one of kind 2. */
    public static final String PREDICTION = """
            {"modelId":2,"modelVersion":1,"outputs":[{"type":"VECTOR","value":[0.0]},{"type":"VECTOR","value":[2.0]}],
             "latencyMs":4}""";

    /** 202 of {@code POST /models/{id}/predict?mode=async}. */
    public static final String PREDICT_JOB = """
            {"jobId":"e07b3a95-2c6d-4f18-9e41-5d8c0b7a6f23","type":"ML_PREDICT","status":"PENDING",
             "createdAt":"2026-12-16T12:20:00Z","correlationId":"1c95d7e2-6a08-4b3f-a7d4-f2e9b05c8136"}""";

    /** 400: the recipe does not say how to predict. */
    public static final String ERROR_RECIPE = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"92e6b1d8-0f47-4ac5-b7e3-4d10c8a5f96b",
             "details":[{"field":"params.predict.data","message":"must use the input: \\"$stack\\""}]}""";

    /** 400: the model cannot work with this input. */
    public static final String ERROR_INPUT = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"c3a80f5e-9d21-4b76-8e04-71f6d2b9a5c8",
             "details":[{"field":"version","message":"the model has no version 7"}]}""";

    /** 409: somebody is training it. */
    public static final String ERROR_TRAINING = """
            {"code":"CONFLICT","status":409,"message":"Model 2 is being trained",
             "correlationId":"57d9e3b2-a64c-4f01-92b8-0c7e5a1d8f46","details":[]}""";

    /** 409: nobody has trained it. */
    public static final String ERROR_NOT_TRAINED = """
            {"code":"CONFLICT","status":409,"message":"Model 2 has not been trained; use POST /models/2/train first",
             "correlationId":"08b4f6c1-3e7d-4a59-b1c2-d95e0a8f7b63","details":[]}""";

    /** 503: ModelForge is on the Mac mini. */
    public static final String ERROR_MODELFORGE = """
            {"code":"ENGINE_NOT_INSTALLED","status":503,
             "message":"Engine 'modelforge' is not installed",
             "correlationId":"4f7a2c9e-b05d-4183-a6f7-e1d8c3b09a52","details":[]}""";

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
