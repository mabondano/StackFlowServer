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
package com.merlab.stackflow.contract.workspace;

/** Real JSON examples of {@code /workspaces} (GSM4.3), for the OpenAPI documentation and for clients. */
public final class WorkspaceExamples {

    /** {@code POST}: a project in the full editor, with the third step selected. */
    public static final String CREATE = """
            {"name":"Audio development","objectType":"PROJECT","objectId":4,
             "uiState":{"layout":"Full editor","selectedNode":2,"zoom":1.25,
                        "panels":{"stack":true,"console":false}}}""";

    /** {@code POST}: without a state of the screen. */
    public static final String CREATE_MINIMAL = """
            {"name":"Audio review","objectType":"PROJECT","objectId":4}""";

    /** {@code PUT}: the screen has changed. */
    public static final String UPDATE = """
            {"name":"Audio development","objectType":"PROJECT","objectId":4,
             "uiState":{"layout":"Results","selectedNode":0,"zoom":1.0,
                        "panels":{"stack":true,"console":true}}}""";

    /** One workspace, as in the answer of {@code POST}, {@code PUT} and {@code GET /workspaces/{id}}. */
    public static final String WORKSPACE = """
            {"id":7,"name":"Audio development","objectType":"PROJECT","objectId":4,
             "uiState":{"layout":"Full editor","selectedNode":2,"zoom":1.25,
                        "panels":{"stack":true,"console":false}},
             "objectAvailable":true,"createdAt":"2026-12-15T12:00:00Z","updatedAt":"2026-12-15T12:30:00Z"}""";

    /** {@code GET /workspaces}: the project of the second one was deleted. */
    public static final String LIST = """
            [{"id":7,"name":"Audio development","objectType":"PROJECT","objectId":4,
              "uiState":{"layout":"Full editor","selectedNode":2},"objectAvailable":true,
              "createdAt":"2026-12-15T12:00:00Z","updatedAt":"2026-12-15T12:30:00Z"},
             {"id":8,"name":"Old prices","objectType":"PROJECT","objectId":2,"objectAvailable":false,
              "createdAt":"2026-12-15T12:05:00Z","updatedAt":"2026-12-15T12:05:00Z"}]""";

    /** 400: the object does not exist, or the user may not see it. */
    public static final String ERROR_OBJECT = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"a3d8f150-7c2b-4e96-b814-5f0c9e6d2a71",
             "details":[{"field":"objectId","message":"there is no PROJECT 99 that you can open"}]}""";

    /** 404: no such workspace, or it belongs to somebody else. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Workspace not found: 42",
             "correlationId":"60e7b2c9-d14f-4a83-95b6-8c3f1d7e0a54","details":[]}""";

    private WorkspaceExamples() {
    }
}
