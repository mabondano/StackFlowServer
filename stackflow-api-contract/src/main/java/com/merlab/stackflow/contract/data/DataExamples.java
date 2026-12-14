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

    /** {@code POST /signals/import}: one channel of an uploaded WAV file (the fileId comes from POST /files). */
    public static final String IMPORT_WAV = """
            {"fileId":"1","format":"WAV","options":{"name":"voice","channel":0}}""";

    /** {@code POST /signals/import}: one column of an uploaded CSV file. */
    public static final String IMPORT_SIGNAL_CSV = """
            {"fileId":"1","format":"CSV","options":{"name":"close prices","delimiter":",","columns":["close"]}}""";

    /** {@code POST /signals/import}: an uploaded picture, its gray values row by row. */
    public static final String IMPORT_IMAGE = """
            {"fileId":"1","format":"IMAGE","options":{"name":"digit 7","channel":"gray"}}""";

    /** {@code POST /datasets/import}: the numeric columns of an uploaded CSV file. */
    public static final String IMPORT_CSV = """
            {"fileId":"1","format":"CSV","options":{"name":"houses","columns":["sqft","bedrooms","age","price"]}}""";

    /** {@code POST /datasets/import}: trading candles. */
    public static final String IMPORT_OHLCV = """
            {"fileId":"1","format":"OHLCV_CSV","options":{"name":"EURUSD H1","timeColumn":"time"}}""";

    /** {@code POST /datasets/import}: an HDF5 file, read by HDF5DataLoader of MerLabCore. */
    public static final String IMPORT_HDF5 = """
            {"fileId":"1","format":"HDF5","options":{"name":"houses","inputs":"/inputs","targets":"/targets"}}""";

    /** 202: the file is large, so a DATA_IMPORT job imports it. */
    public static final String IMPORT_JOB = """
            {"jobId":"9a4c2e71-3b58-4d06-8f1a-5c7e2b9d0f36","type":"DATA_IMPORT","status":"PENDING",
             "createdAt":"2026-12-14T12:00:00Z","correlationId":"2b8f4a61-9c3e-47d5-a0b2-6e1f8d3c7a95"}""";

    /** 404: unknown file, or the file of another user. */
    public static final String ERROR_FILE_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"File not found: 42",
             "correlationId":"6f1d3b85-2a7c-4e09-b4d6-8c0e5a2f9b13","details":[]}""";

    /** 400: a format that does not make this kind of data. */
    public static final String ERROR_FORMAT = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"c4a9e7d2-5f1b-4038-9e6a-7b2d0c8f1e54",
             "details":[{"field":"format",
               "message":"OHLCV_CSV does not make a signal; use one of [WAV, CSV, JSON, HDF5, IMAGE]"}]}""";

    /** {@code POST /db-connections}: the MariaDB database of the MerLabCore demos (step E32.3). */
    public static final String CONNECTION_CREATE = """
            {"name":"MerLabCore demos","type":"MARIADB","host":"localhost","port":3306,"database":"test",
             "user":"root","password":"your password"}""";

    /** {@code PUT /db-connections/{id}}: without password, the stored one stays. */
    public static final String CONNECTION_UPDATE = """
            {"name":"MerLabCore demos (read)","type":"MARIADB","host":"localhost","port":3306,"database":"test",
             "user":"root"}""";

    /** A connection as the server shows it: never the password. */
    public static final String CONNECTION = """
            {"id":2,"name":"MerLabCore demos","type":"MARIADB","host":"localhost","port":3306,"database":"test",
             "user":"root","passwordSet":true,"createdAt":"2026-12-14T12:00:00Z"}""";

    /** {@code GET /db-connections}. */
    public static final String CONNECTIONS = """
            [{"id":2,"name":"MerLabCore demos","type":"MARIADB","host":"localhost","port":3306,"database":"test",
              "user":"root","passwordSet":true,"createdAt":"2026-12-14T12:00:00Z"}]""";

    /** {@code POST /db-connections/{id}/test}: it worked. */
    public static final String CONNECTION_OK = """
            {"success":true,"message":"connected","latencyMs":18,"serverVersion":"MariaDB 11.4.5-MariaDB"}""";

    /** {@code POST /db-connections/{id}/test}: the database said no; still 200. */
    public static final String CONNECTION_FAILED = """
            {"success":false,"message":"(conn=12) Access denied for user 'root'@'localhost' (using password: YES)",
             "latencyMs":null,"serverVersion":null}""";

    /** {@code POST /db-connections/{id}/import}: the houses of the demo table of E32.3. */
    public static final String QUERY_IMPORT = """
            {"query":"SELECT sqft, bedrooms, age, price FROM house_prices","datasetName":"houses from MariaDB",
             "maxRows":100000}""";

    /** 404: unknown id, or the connection of another user. */
    public static final String ERROR_CONNECTION_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Database connection not found: 42",
             "correlationId":"8d2f6a13-4c9b-4e70-b1a5-0f3e7c2d9b68","details":[]}""";

    /** 409: the server has no key for the passwords. */
    public static final String ERROR_NO_SECRET = """
            {"code":"CAPABILITY_NOT_SUPPORTED","status":409,
             "message":"Database passwords cannot be stored or read: stackflow.dbconnections.secret \
            (at least 32 characters) is not set in the configuration",
             "correlationId":"3a7e1c94-6b2d-4f05-8c39-d1e0b5a7f246","details":[]}""";

    private DataExamples() {
    }
}
