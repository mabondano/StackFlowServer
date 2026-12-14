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
package com.merlab.stackflow.contract.data;

/** Swagger examples of {@code /signals}, {@code /signal-groups} and {@code /datasets} (F2.4). */
public final class DataExamples {

    /** {@code POST /signals}: a signal without values; they come from an import or from the stack. */
    public static final String SIGNAL_CREATE = """
            {"name":"voice","description":"First take, left channel","unit":"V","sampleRate":44100.0,
             "meta":{"channel":0}}""";

    /** {@code PUT /signals/{id}}: new name and description. */
    public static final String SIGNAL_UPDATE = """
            {"name":"voice filtered","description":"Low-pass at 3.4 kHz","unit":"V","sampleRate":44100.0}""";

    /** One signal. */
    public static final String SIGNAL = """
            {"id":12,"name":"voice","description":"First take, left channel","unit":"V","sampleRate":44100.0,
             "length":88200,"meta":{"channel":0},"createdAt":"2026-12-14T12:00:00Z"}""";

    /** {@code GET /signals}. */
    public static final String SIGNALS = """
            [{"id":12,"name":"voice","unit":"V","sampleRate":44100.0,"length":88200,"meta":{},
              "createdAt":"2026-12-14T12:00:00Z"},
             {"id":13,"name":"EURUSD close","unit":"USD","length":8760,"meta":{},"createdAt":"2026-12-14T12:05:00Z"}]""";

    /** {@code GET /signals/{id}/data?offset=0&limit=4}. */
    public static final String SIGNAL_PAGE = """
            {"signalId":12,"offset":0,"limit":4,"total":88200,"values":[0.0,0.12,0.25,0.31]}""";

    /** {@code POST /signal-groups}. */
    public static final String GROUP_CREATE = """
            {"name":"stereo take 1","description":"Left and right channel","signalIds":[]}""";

    /** One group. */
    public static final String GROUP = """
            {"id":2,"name":"stereo take 1","description":"Left and right channel","signalIds":[12,13],
             "createdAt":"2026-12-14T12:00:00Z"}""";

    /** {@code GET /signal-groups}. */
    public static final String GROUPS = """
            [{"id":2,"name":"stereo take 1","signalIds":[12,13],"createdAt":"2026-12-14T12:00:00Z"}]""";

    /** One dataset. */
    public static final String DATASET = """
            {"id":3,"name":"EURUSD H1","columns":["time","open","high","low","close","volume"],"rows":8760,
             "format":"OHLCV_CSV","origin":"IMPORT","createdAt":"2026-12-14T12:00:00Z"}""";

    /** {@code GET /datasets}. */
    public static final String DATASETS = """
            [{"id":3,"name":"EURUSD H1","columns":["time","open","high","low","close","volume"],"rows":8760,
              "format":"OHLCV_CSV","origin":"IMPORT","createdAt":"2026-12-14T12:00:00Z"}]""";

    /** {@code PUT /datasets/{id}}: only the name is read. */
    public static final String DATASET_RENAME = """
            {"name":"EURUSD H1 2026"}""";

    /** {@code GET /datasets/{id}/data?offset=0&limit=2}. */
    public static final String DATASET_PAGE = """
            {"datasetId":3,"offset":0,"limit":2,"total":8760,"columns":["open","close"],
             "rows":[[1.0841,1.0846],[1.0846,1.0839]]}""";

    /** 404: unknown id, or the signal of another user. */
    public static final String ERROR_SIGNAL_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Signal not found: 42",
             "correlationId":"5e8a1d37-4b2c-49f0-a6d3-c17e9b0f2a58","details":[]}""";

    /** 404: unknown id, or the group of another user. */
    public static final String ERROR_GROUP_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Signal group not found: 42",
             "correlationId":"a3f60c92-7d1e-4b85-9c24-6e0b8d1f3a75","details":[]}""";

    /** 404: unknown id, or the dataset of another user. */
    public static final String ERROR_DATASET_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Dataset not found: 42",
             "correlationId":"d1b74e08-2f9a-4c63-8e15-b90a3c6d7f21","details":[]}""";

    /** 400: no name. */
    public static final String ERROR_VALIDATION = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"7c2e9f41-0a6b-4d38-b5e1-3f8d2a9c6b04",
             "details":[{"field":"name","message":"must not be blank"}]}""";

    private DataExamples() {
    }
}
