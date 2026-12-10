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
package com.merlab.stackflow.contract.project;

/**
 * Real JSON examples of {@code /projects} (C4.2), for the OpenAPI documentation ({@code @ExampleObject}) and for
 * clients. {@code ProjectExamplesTest} reads each one into its DTO and validates it.
 */
public final class ProjectExamples {

    /** {@code POST /projects}: an audio project. */
    public static final String CREATE = """
            {"name":"Audio filters","description":"FFT and low-pass experiments with voice recordings"}""";

    /** {@code POST /projects}: only the name is needed. */
    public static final String CREATE_MINIMAL = """
            {"name":"EURUSD daily signals"}""";

    /** {@code PUT /projects/{id}}: new name and description. */
    public static final String UPDATE = """
            {"name":"Audio filters","description":"Low-pass at 3.4 kHz works best for voice"}""";

    /** One project, as in the answer of {@code POST}, {@code PUT} and {@code GET /projects/{id}}. */
    public static final String PROJECT = """
            {"id":4,"name":"Audio filters","description":"FFT and low-pass experiments with voice recordings",
             "ownerId":3,"createdAt":"2026-12-10T12:00:00Z"}""";

    /** {@code GET /projects}: the projects the user may see. */
    public static final String LIST = """
            [{"id":4,"name":"Audio filters","description":"FFT and low-pass experiments with voice recordings",
              "ownerId":3,"createdAt":"2026-12-10T12:00:00Z"},
             {"id":5,"name":"EURUSD daily signals","ownerId":4,"createdAt":"2026-12-10T12:10:00Z"}]""";

    /** {@code POST /projects/{id}/members} (C4.3): only the id of the user. */
    public static final String ADD_MEMBER = """
            {"userId":4}""";

    /** Answer of {@code POST /projects/{id}/members}. */
    public static final String MEMBER = """
            {"userId":4,"username":"buddy"}""";

    /** {@code GET /projects/{id}/members}. */
    public static final String MEMBERS = """
            [{"userId":4,"username":"buddy"},{"userId":5,"username":"milly"}]""";

    /** 400: the user to add does not exist. */
    public static final String ERROR_UNKNOWN_USER = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"2c9a6e10-d7b3-4f58-8a41-7e5f0b3d9c26",
             "details":[{"field":"userId","message":"there is no user 99"}]}""";

    /** 409: the user is already a member. */
    public static final String ERROR_ALREADY_MEMBER = """
            {"code":"CONFLICT","status":409,"message":"User 4 is already a member of project 4",
             "correlationId":"e6410b7f-58c2-4da9-b3f0-19d8a7c5e243","details":[]}""";

    /** 404: the user to remove is not a member. */
    public static final String ERROR_NOT_A_MEMBER = """
            {"code":"NOT_FOUND","status":404,"message":"User 5 is not a member of project 4",
             "correlationId":"93b5d1c8-0e7a-46f2-a8c9-5f2e6b4d7013","details":[]}""";

    /** 403: a member wants to manage the members. */
    public static final String ERROR_MEMBERS_NOT_OWNER = """
            {"code":"FORBIDDEN","status":403,
             "message":"Only the owner or an ADMIN may manage the members of project 4",
             "correlationId":"4a7f2e95-c1d6-40b8-97e3-b60d8c5a1f74","details":[]}""";

    /** 400: a project without name. */
    public static final String ERROR_VALIDATION = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"5d2b8a41-7c0e-4f93-a6b8-1e9f3c7d2058",
             "details":[{"field":"name","message":"must not be blank"}]}""";

    /** 403: a member wants to change the project of someone else. */
    public static final String ERROR_NOT_OWNER = """
            {"code":"FORBIDDEN","status":403,"message":"Only the owner or an ADMIN may change project 4",
             "correlationId":"8e1f6c35-2a9d-4b70-95c4-d3a07b6e4f12","details":[]}""";

    /** 404: no such project, or the user may not see it. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"Project not found: 42",
             "correlationId":"b7c94e02-15fa-4d8b-8e63-f0a2d5c71946","details":[]}""";

    /** 409: signals belong to the project. */
    public static final String ERROR_HAS_SIGNALS = """
            {"code":"CONFLICT","status":409,"message":"Project 4 still has signals",
             "correlationId":"0f3a7d68-e4b1-49c5-b2d7-6a8c1e5f9b30","details":[]}""";

    private ProjectExamples() {
    }
}
