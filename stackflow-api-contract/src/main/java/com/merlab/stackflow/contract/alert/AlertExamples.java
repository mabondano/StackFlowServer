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
package com.merlab.stackflow.contract.alert;

/** Ready-to-run examples for Swagger UI of {@code /alert-rules} and {@code /alerts} (I3.2). */
public final class AlertExamples {

    /** Body of {@code POST /alert-rules} (ADMIN): the server has little memory left (K1.4). */
    public static final String CREATE_MEMORY = """
            {"name":"Little memory left","metric":"jvm.heap.used.percent","condition":"GT","threshold":90,
             "severity":"CRITICAL","cooldownSeconds":600}""";

    /** Body of {@code POST /alert-rules} (ADMIN): a job has failed since the last look. */
    public static final String CREATE_FAILURES = """
            {"name":"A job has failed","metric":"jobs.failed.total","condition":"RATE","threshold":0,
             "severity":"WARNING","cooldownSeconds":60}""";

    /** Body of {@code POST /alert-rules} (ADMIN): too many jobs wait. */
    public static final String CREATE_QUEUE = """
            {"name":"Too many jobs wait","metric":"jobs.pending","condition":"GT","threshold":20,
             "severity":"WARNING","cooldownSeconds":600}""";

    /** Body of {@code POST /alert-rules}: the last forecast price. */
    public static final String CREATE = """
            {"name":"EURUSD forecast is high","streamId":3,"metric":"output","condition":"GT","threshold":1.09,
             "severity":"WARNING","cooldownSeconds":300}""";

    /** Body of {@code POST /alert-rules}: a metric of the algorithm. */
    public static final String CREATE_RATE = """
            {"name":"The trend changes","streamId":3,"metric":"autoregressiveCoefficient","condition":"RATE",
             "threshold":0.2,"severity":"INFO"}""";

    /** Body of {@code POST /alert-rules}: only at the moment when the fast mean passes the slow one (DA-028). */
    public static final String CREATE_CROSS = """
            {"name":"EURUSD: the fast mean goes above","streamId":3,"metric":"output","condition":"CROSS_UP",
             "threshold":0,"severity":"INFO","cooldownSeconds":0,"signal":"REVIEW"}""";

    /** Body of {@code POST /alert-rules}: an alert says SELL and runs a saved scenario and a use case (I3.3). */
    public static final String CREATE_ACTIONS = """
            {"name":"EURUSD is too high","streamId":3,"metric":"output","condition":"GT","threshold":1.1,
             "severity":"CRITICAL","cooldownSeconds":3600,"signal":"SELL","scenarioId":12,"useCaseId":5}""";

    /** Body of {@code PUT /alert-rules/{id}}. */
    public static final String UPDATE = """
            {"name":"EURUSD forecast is low","streamId":3,"metric":"output","condition":"LT","threshold":1.08,
             "severity":"CRITICAL","cooldownSeconds":60,"enabled":true}""";

    /** One rule. */
    public static final String RULE = """
            {"id":4,"name":"EURUSD forecast is high","streamId":3,"metric":"output","condition":"GT","threshold":1.09,
             "severity":"WARNING","cooldownSeconds":300,"enabled":true}""";

    /** Answer of {@code GET /alert-rules}. */
    public static final String RULES = "[" + RULE + "]";

    /** Answer of {@code PUT /alerts/{id}/ack}. */
    public static final String ACKNOWLEDGED = """
            {"id":77,"ruleId":4,"ruleName":"EURUSD forecast is high","streamId":3,"windowIndex":118,"metric":"output",
             "condition":"GT","threshold":1.09,"value":1.0912,"severity":"WARNING","message":"output 1.0912 > 1.09",
             "state":"ACKNOWLEDGED","triggeredAt":"2026-12-16T12:00:00.150Z","acknowledgedBy":1,
             "acknowledgedAt":"2026-12-16T12:05:00.020Z","signal":"SELL",
             "scenarioJobId":"5b0c7a52-1f2e-4c1b-9c53-0d7a1f3e6b11"}""";

    /** Answer of {@code GET /alerts}. */
    public static final String PAGE = """
            {"items":[{"id":77,"ruleId":4,"ruleName":"EURUSD forecast is high","streamId":3,"windowIndex":118,
                       "metric":"output","condition":"GT","threshold":1.09,"value":1.0912,"severity":"WARNING",
                       "message":"output 1.0912 > 1.09","state":"OPEN","triggeredAt":"2026-12-16T12:00:00.150Z",
                       "signal":"SELL","scenarioJobId":"5b0c7a52-1f2e-4c1b-9c53-0d7a1f3e6b11"}],
             "total":1,"offset":0,"limit":50}""";

    /** 400: unknown stream. */
    public static final String ERROR_STREAM = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "details":[{"field":"streamId","message":"there is no stream 99 that you can see"}]}""";

    /** 400: unknown scenario. */
    public static final String ERROR_SCENARIO = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "details":[{"field":"scenarioId","message":"there is no scenario 99 that you can see"}]}""";

    /** 404: unknown rule. */
    public static final String ERROR_RULE_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Alert rule not found: 99","details":[]}""";

    /** 404: unknown alert. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Alert not found: 99","details":[]}""";

    private AlertExamples() {
    }
}
