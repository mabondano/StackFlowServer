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
package com.merlab.stackflow.contract.stream;

/** Ready-to-run examples for Swagger UI of {@code /streams} (I1.4). */
public final class StreamExamples {

    /** Body of {@code POST /streams}: prices with the pipeline of the trading example. */
    public static final String CREATE = """
            {"name":"EURUSD close","description":"The next 5 prices after every 60 candles","sourceType":"REST",
             "window":{"type":"SLIDING","unit":"COUNT","size":60,"slide":1},"projectId":4,
             "config":{"window":5,"horizon":5},"retentionDays":7}""";

    /** Body of {@code POST /streams}: a window of time. */
    public static final String CREATE_TIME = """
            {"name":"EURUSD ticks","sourceType":"REST",
             "window":{"type":"TUMBLING","unit":"MILLISECONDS","size":60000},"projectId":4,
             "config":{"window":5,"horizon":5}}""";

    /** Body of {@code POST /streams}: live prices of Kraken, the mean of every 10 seconds or what the pipeline does. */
    public static final String CREATE_KRAKEN = """
            {"name":"EURUSD live","sourceType":"KRAKEN","source":{"symbol":"EUR/USD"},
             "window":{"type":"TUMBLING","unit":"MILLISECONDS","size":10000},"projectId":4}""";

    /** Body of {@code POST /streams}: live prices of Binance; buy and sell are two signals. */
    public static final String CREATE_BINANCE = """
            {"name":"BTC live","sourceType":"BINANCE","source":{"symbol":"BTC/USDT","values":["bid","ask"]},
             "window":{"type":"SLIDING","unit":"COUNT","size":100,"slide":20},"projectId":4}""";

    /** Body of {@code POST /streams}: a stored CSV as if it were live, ten hours in a second. */
    public static final String CREATE_FILE = """
            {"name":"EURUSD from a file","sourceType":"FILE",
             "source":{"fileId":7,"values":["close"],"timeColumn":"time","speed":36000},
             "window":{"type":"SLIDING","unit":"COUNT","size":60,"slide":1},"projectId":4,
             "config":{"window":5,"horizon":5}}""";

    /** Body of {@code PUT /streams/{id}}. */
    public static final String UPDATE = """
            {"name":"EURUSD close","description":"The next 10 prices after every 120 candles","sourceType":"REST",
             "window":{"type":"SLIDING","unit":"COUNT","size":120,"slide":1},"projectId":4,
             "config":{"window":5,"horizon":10},"retentionDays":30}""";

    /** Answer: not started yet. */
    public static final String STREAM = """
            {"id":3,"name":"EURUSD close","description":"The next 5 prices after every 60 candles","sourceType":"REST",
             "window":{"type":"SLIDING","unit":"COUNT","size":60,"slide":1},"projectId":4,"pipelineVersion":1,
             "config":{"window":5,"horizon":5},"retentionDays":7,"state":"CREATED","droppedPoints":0,"createdBy":1,
             "createdAt":"2026-12-16T12:00:00Z"}""";

    /** Answer of {@code POST /streams/{id}/start}. */
    public static final String RUNNING = """
            {"id":3,"name":"EURUSD close","description":"The next 5 prices after every 60 candles","sourceType":"REST",
             "window":{"type":"SLIDING","unit":"COUNT","size":60,"slide":1},"projectId":4,"pipelineVersion":1,
             "config":{"window":5,"horizon":5},"retentionDays":7,"state":"RUNNING","droppedPoints":0,"createdBy":1,
             "createdAt":"2026-12-16T12:00:00Z"}""";

    /** Answer of {@code POST /streams/{id}/stop}. */
    public static final String STOPPED = """
            {"id":3,"name":"EURUSD close","description":"The next 5 prices after every 60 candles","sourceType":"REST",
             "window":{"type":"SLIDING","unit":"COUNT","size":60,"slide":1},"projectId":4,"pipelineVersion":1,
             "config":{"window":5,"horizon":5},"retentionDays":7,"state":"STOPPED","droppedPoints":0,"createdBy":1,
             "createdAt":"2026-12-16T12:00:00Z"}""";

    /** Answer of {@code GET /streams}. */
    public static final String PAGE = """
            {"items":[{"id":3,"name":"EURUSD close","sourceType":"REST",
                       "window":{"type":"SLIDING","unit":"COUNT","size":60,"slide":1},"projectId":4,"pipelineVersion":1,
                       "config":{"window":5,"horizon":5},"retentionDays":7,"state":"RUNNING","droppedPoints":0,
                       "createdBy":1,"createdAt":"2026-12-16T12:00:00Z"}],
             "total":1,"offset":0,"limit":50}""";

    /** Answer of {@code GET /streams/{id}/results}: one window failed, the stream went on. */
    public static final String RESULTS = """
            {"items":[{"streamId":3,"windowIndex":1,"windowStart":1,"windowEnd":61,"pointCount":60,
                       "outputs":[{"type":"VECTOR","value":[1.0891,1.0892,1.0893,1.0894,1.0895]}],
                       "metrics":{"autoregressiveCoefficient":0.8172},"producedAt":"2026-12-16T12:01:00.120Z"},
                      {"streamId":3,"windowIndex":0,"windowStart":0,"windowEnd":60,"pointCount":60,
                       "error":{"code":"VALIDATION_FAILED","status":400,
                                "message":"The points of a window need the same number of values, not 1 and 2",
                                "details":[]},
                       "producedAt":"2026-12-16T12:00:00.080Z"}],
             "total":2,"offset":0,"limit":50}""";

    /** Body of {@code POST /streams/{id}/events}: six prices for a window of points. */
    public static final String EVENTS = """
            {"points":[{"values":[1.0841]},{"values":[1.0843]},{"values":[1.0842]},{"values":[1.0846]},
                       {"values":[1.0848]},{"values":[1.0847]}]}""";

    /** Body of {@code POST /streams/{id}/events}: with the time, for a window in milliseconds. */
    public static final String EVENTS_TIME = """
            {"points":[{"timestamp":1796472000000,"values":[1.0841]},{"timestamp":1796472030000,"values":[1.0843]},
                       {"timestamp":1796472060000,"values":[1.0842]}]}""";

    /** 400: a window in milliseconds needs the time. */
    public static final String ERROR_TIMESTAMP = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "details":[{"field":"points[0].timestamp","message":"a window in milliseconds needs it"}]}""";

    /** 409: points for a stream that does not run. */
    public static final String ERROR_NOT_STARTED = """
            {"code":"CONFLICT","status":409,"message":"Stream 3 is not running; start it first","details":[]}""";

    /** 400: the project has no pipeline. */
    public static final String ERROR_NO_PIPELINE = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "details":[{"field":"pipelineVersion","message":"project 4 has no pipeline yet"}]}""";

    /** 403: somebody else's stream. */
    public static final String ERROR_NOT_CREATOR = """
            {"code":"FORBIDDEN","status":403,
             "message":"Only its creator or an ADMIN may change, start, stop or feed stream 3","details":[]}""";

    /** 404: unknown id. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Stream not found: 99","details":[]}""";

    /** 409: it runs. */
    public static final String ERROR_RUNNING = """
            {"code":"CONFLICT","status":409,"message":"Stream 3 is running; stop it first","details":[]}""";

    /** 409: a value of the configuration is missing. */
    public static final String ERROR_MISSING = """
            {"code":"CONFLICT","status":409,"message":"Stream 3 cannot run; missing: config.window",
             "details":[{"field":"config.window","message":"the program uses this name"}]}""";

    /** 409: it does not run. */
    public static final String ERROR_NOT_RUNNING = """
            {"code":"CONFLICT","status":409,"message":"Stream 3 is not running","details":[]}""";

    private StreamExamples() {
    }
}
