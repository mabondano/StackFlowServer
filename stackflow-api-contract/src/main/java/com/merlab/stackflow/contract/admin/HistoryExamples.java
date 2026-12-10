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
package com.merlab.stackflow.contract.admin;

/**
 * Real JSON examples of {@code /history} (C5.4), for the OpenAPI documentation ({@code @ExampleObject}) and for clients.
 * {@code HistoryExamplesTest} reads each one into its DTO and validates it.
 */
public final class HistoryExamples {

    /** {@code GET /history}: the newest entry first; the user of the last one was deleted since. */
    public static final String PAGE = """
            {"items":[
              {"id":42,"userId":1,"username":"admin","entityType":"USER","entityId":6,"action":"DELETE",
               "description":"user grace deleted","date":"2026-12-10T18:30:00Z"},
              {"id":41,"userId":1,"username":"admin","action":"LOGIN","date":"2026-12-10T18:29:12Z"},
              {"id":40,"username":"grace","entityType":"PROJECT","entityId":4,"action":"CREATE",
               "description":"project Audio filters created","date":"2026-12-10T17:05:44Z"}],
             "total":3,"offset":0,"limit":50}""";

    /** 400: {@code from} is not a time. */
    public static final String ERROR_TIME = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"5b9e03d7-61fa-4c8b-92d4-e7a1f0c35d26",
             "details":[{"field":"from","message":"must be an ISO-8601 time such as 2026-12-10T00:00:00Z"}]}""";

    private HistoryExamples() {
    }
}
