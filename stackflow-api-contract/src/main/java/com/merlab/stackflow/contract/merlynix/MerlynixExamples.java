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
package com.merlab.stackflow.contract.merlynix;

/** Ready-to-run examples for Swagger UI of {@code /merlynix} (N2.3). */
public final class MerlynixExamples {

    /** Body of {@code POST /merlynix/programs}: tells when a fast mean passes a slow one. */
    public static final String CREATE = """
            {"name":"two_means","description":"Says when the fast mean passes the slow one","code":
              "pipeline two_means\\n\
                input: price\\n\
                param fast = 5\\n\
                param slow = 20\\n\
                diff = movavg(price, fast) - movavg(price, slow)\\n\
                output: last(diff)\\n\
                alert REVIEW \\"The fast mean goes above\\" when crosses_up(diff, 0)\\n\
                alert REVIEW \\"The fast mean goes below\\" when crosses_down(diff, 0)\\nend"}""";

    /** Body of {@code POST /merlynix/programs}: only functions, which become operations. */
    public static final String CREATE_FUNCTIONS = """
            {"name":"averages","description":"Functions for other programs","code":
              "function smooth(x, n)\\n\
                  return movavg(movavg(x, n), n)\\n\
                end\\n\
                function distance(x, n)\\n\
                  return last(x) - last(smooth(x, n))\\n\
                end"}""";

    /** Body of {@code PUT /merlynix/programs/{id}}. */
    public static final String UPDATE = """
            {"name":"averages","description":"Now with three means","code":
              "function smooth(x, n)\\n\
                  return movavg(movavg(movavg(x, n), n), n)\\n\
                end\\n\
                function distance(x, n)\\n\
                  return last(x) - last(smooth(x, n))\\n\
                end"}""";

    /** Answer: a saved program. */
    public static final String PROGRAM = """
            {"id":3,"name":"averages","description":"Functions for other programs",
             "code":"function smooth(x, n)\\n  return movavg(movavg(x, n), n)\\nend",
             "inputs":[],"params":[],"outputs":0,
             "functions":[{"name":"smooth","parameters":["x","n"],"operation":"averages.smooth"}],
             "createdBy":1,"createdAt":"2026-12-17T20:00:00Z","updatedAt":"2026-12-17T20:00:00Z"}""";

    /** Answer of {@code GET /merlynix/programs}. */
    public static final String PAGE = "{\"items\":[" + PROGRAM + "],\"total\":1,\"offset\":0,\"limit\":50}";

    /** Body of {@code POST /merlynix/run}: a program that was never saved. */
    public static final String RUN = """
            {"inputs":[{"type":"SIGNAL","value":[1.0881,1.0874,1.0868,1.0859,1.0851,1.0890]}],
             "config":{"fast":2,"slow":4},"code":
              "pipeline two_means\\n\
                input: price\\n\
                param fast = 5\\n\
                param slow = 20\\n\
                diff = movavg(price, fast) - movavg(price, slow)\\n\
                output: last(diff)\\n\
                alert REVIEW \\"The fast mean goes above\\" when crosses_up(diff, 0)\\n\
                alert REVIEW \\"The fast mean goes below\\" when crosses_down(diff, 0)\\nend"}""";

    /** Body of {@code POST /merlynix/run}: looks for the mean that is farthest below the last price. */
    public static final String RUN_LOOP = """
            {"inputs":[{"type":"SIGNAL","value":[1.0842,1.0851,1.0847,1.0863,1.0871,1.0866,1.0859,1.0868,1.0874,1.0881,
              1.0879,1.0890]}],
             "code":
              "pipeline best_mean\\n\
                  input: price\\n\
                  best = 0\\n\
                  length = 0\\n\
                  for n = 2 to 5\\n\
                    distance = last(price) - last(movavg(price, n))\\n\
                    if distance > best\\n\
                      best = distance\\n\
                      length = n\\n\
                    end\\n\
                  end\\n\
                  output: length, best\\n\
                end"}""";

    /** Body of {@code POST /merlynix/run}: an algorithm of MerLabCore. */
    public static final String RUN_ALGORITHM = """
            {"inputs":[{"type":"SIGNAL","value":[1.0842,1.0851,1.0847,1.0863,1.0871,1.0866,1.0859,1.0868,1.0874,1.0881,
              1.0879,1.0890]}],
             "config":{"horizon":5},"code":
              "pipeline forecast\\n\
                  input: price\\n\
                  param horizon = 3\\n\
                  model arima = \\"com.merlab.signals.ml.Arima110Processor\\"\\n\
                  next = arima.fit(series: movavg(price, 3)).forecast(horizon: horizon)\\n\
                  output: next\\n\
                  alert REVIEW \\"The forecast goes up\\" when last(next) > last(price)\\n\
                end"}""";

    /** Body of {@code POST /merlynix/run} with a saved program; write your own id. */
    public static final String RUN_SAVED = """
            {"programId":3,"inputs":[{"type":"SIGNAL","ref":"signal:12"}],"config":{"fast":5,"slow":20}}""";

    /** Answer of {@link #RUN}. */
    public static final String RESULT = """
            {"outputs":[{"type":"SCALAR","value":0.00035}],
             "alerts":[{"program":"two_means","signal":"REVIEW","message":"The fast mean goes above"}]}""";

    /** 400: two problems. */
    public static final String ERROR_CODE = """
            {"code":"VALIDATION_FAILED","status":400,
             "message":"The program is not correct: line 3, column 25: unexpected 5",
             "correlationId":"7b1e9c52-3f80-4a6d-92e7-c05d8f4b1a36",
             "details":[{"field":"code","message":"line 3, column 25: unexpected 5"}]}""";

    /** 403: somebody else's program. */
    public static final String ERROR_NOT_YOURS = """
            {"code":"FORBIDDEN","status":403,
             "message":"Only who has created the Merlynix program 3 or an ADMIN may change it",
             "correlationId":"1f6a3d8b-90c4-47e2-b5d1-8a3e7c2f9b64","details":[]}""";

    /** 404: there is no such program. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Merlynix program not found: 99",
             "correlationId":"c27f5b1e-4a90-4d3c-8b6e-91d0f7a2e358","details":[]}""";

    /** 409: the name is taken. */
    public static final String ERROR_NAME = """
            {"code":"CONFLICT","status":409,
             "message":"There is already a Merlynix program two_means; choose another name, or change it with PUT \
            /merlynix/programs/3",
             "correlationId":"d94c0a7e-6b25-4f13-8e9a-2f7b3c5d1e80","details":[]}""";

    /** 422: a signal where a number is needed. */
    public static final String ERROR_LINE = """
            {"code":"UNPROCESSABLE_RESULT","status":422,
             "message":"line 4: price must be a number, not a SIGNAL of 60 values; use last(...) or mean(...)",
             "correlationId":"c27f5b1e-4a90-4d3c-8b6e-91d0f7a2e358","details":[]}""";

    private MerlynixExamples() {
    }
}
