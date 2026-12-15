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
package com.merlab.stackflow.contract.archive;

/** Real JSON examples of {@code /archives} (G5.3), for OpenAPI and for clients. */
public final class ArchiveExamples {

    /** One page of the list. */
    public static final String PAGE = """
            {"items":[{"id":41,"entityType":"SCENARIO","entityId":6,"version":4,
                       "description":"before the rollback to version 3: bad window","sizeBytes":214,"createdBy":1,
                       "createdAt":"2026-12-15T13:00:00Z"},
                      {"id":40,"entityType":"SCENARIO","entityId":6,"version":3,"description":"before a change",
                       "sizeBytes":212,"createdBy":1,"createdAt":"2026-12-15T12:00:00Z"}],
             "total":2,"offset":0,"limit":50}""";

    /** One version with its content. */
    public static final String ARCHIVE = """
            {"id":40,"entityType":"SCENARIO","entityId":6,"version":3,"description":"before a change",
             "content":{"name":"EURUSD calm","projectId":4,"pipelineVersion":3,
                        "data":[{"ref":"signal:12","role":"input"}],"config":{"window":20},"stackSnapshot":[]},
             "sizeBytes":212,"createdBy":1,"createdAt":"2026-12-15T12:00:00Z"}""";

    /** {@code POST …/rollback}; the body is optional. */
    public static final String ROLLBACK = """
            {"reason":"bad window"}""";

    /** The answer to {@link #ROLLBACK}. */
    public static final String ROLLED_BACK = """
            {"reason":"bad window","archiveId":40,"entityType":"SCENARIO","entityId":6,"backupArchiveId":41,
             "rolledBackAt":"2026-12-15T13:00:00Z"}""";

    /** 400: the list needs the object. */
    public static final String ERROR_FILTER = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"3f0d7a51-c2b8-4e66-9a1d-58e4b07c92f3",
             "details":[{"field":"entityType","message":"must match \\"SCENARIO|USE_CASE\\""}]}""";

    /** 400: the signal of the old version was deleted. */
    public static final String ERROR_GONE = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"8b64e0c9-17fa-4d25-b3c8-e92a6f5d0471",
             "details":[{"field":"data[0].ref","message":"there is no signal:12 that the scenario can use"}]}""";

    /** 403: a member of the project. */
    public static final String ERROR_FORBIDDEN = """
            {"code":"FORBIDDEN","status":403,"message":"Only its creator or an ADMIN may change scenario 6",
             "correlationId":"d1c95b7e-60a3-4f82-8e4b-2a7f93d6c508","details":[]}""";

    /** 404: no such version, or its object belongs to somebody else. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Archive not found: 99",
             "correlationId":"5a2e8f14-b9d7-4c30-a6f1-7c03e5b8d962","details":[]}""";

    private ArchiveExamples() {
    }
}
