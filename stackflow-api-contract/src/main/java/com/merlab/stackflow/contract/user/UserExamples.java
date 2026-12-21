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
package com.merlab.stackflow.contract.user;

/**
 * Real JSON examples of {@code /users} (C2.3), for the OpenAPI documentation ({@code @ExampleObject}) and for
 * clients. {@code UserExamplesTest} reads each one into its DTO and validates it: an example that does not match the
 * contract breaks the build.
 */
public final class UserExamples {

    /** {@code POST /users}: a new analyst. */
    public static final String CREATE = """
            {"username":"grace","email":"grace.hopper@merlab.local","password":"C0bol-Compiler-1959",
             "roles":["ANALYST"]}""";

    /** {@code POST /users} without roles: the user gets VIEWER. */
    public static final String CREATE_VIEWER = """
            {"username":"linus","email":"linus@merlab.local","password":"Penguin-Kernel-91"}""";

    /** {@code PUT /users/{id}}: only a new e-mail. */
    public static final String UPDATE_EMAIL = """
            {"email":"grace@navy.merlab.local"}""";

    /** {@code PUT /users/{id}}: only a new password. */
    public static final String UPDATE_PASSWORD = """
            {"password":"Nanosecond-Wire-30cm"}""";

    /** {@code PUT /users/me/password}. */
    public static final String CHANGE_PASSWORD = """
            {"currentPassword":"C0bol-Compiler-1959","newPassword":"Nanosecond-Wire-30cm"}""";

    /** 400: the password of now is wrong. */
    public static final String ERROR_CURRENT_PASSWORD = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"5e8d2a6f-1b7c-4c09-9e3a-7f4b0d1c6e82",
             "details":[{"field":"currentPassword","message":"is not your password"}]}""";

    /** 403: with an API key instead of a login. */
    public static final String ERROR_NEEDS_LOGIN = """
            {"code":"FORBIDDEN","status":403,"message":"This needs a login; an API key is not enough",
             "correlationId":"5e8d2a6f-1b7c-4c09-9e3a-7f4b0d1c6e82","details":[]}""";

    /** {@code PUT /users/{id}/roles}: all roles of the user, replacing the old ones. */
    public static final String ROLES = """
            {"roles":["ANALYST","AUDITOR"]}""";

    /** {@code GET /users/{id}}, answer of {@code POST} and {@code PUT}: one user, never with its password. */
    public static final String USER = """
            {"id":6,"username":"grace","email":"grace.hopper@merlab.local","roles":["ANALYST"],
             "createdAt":"2026-12-08T18:42:07Z"}""";

    /** {@code GET /users}: all users. */
    public static final String USER_LIST = """
            [{"id":3,"username":"admin","email":"admin@root.com","roles":["ADMIN"],
              "createdAt":"2025-06-14T09:12:44Z"},
             {"id":4,"username":"buddy","email":"buddy@local.com","roles":["ANALYST"],
              "createdAt":"2025-06-14T09:12:45Z"},
             {"id":6,"username":"grace","email":"grace.hopper@merlab.local","roles":["ANALYST","AUDITOR"],
              "createdAt":"2026-12-08T18:42:07Z"}]""";

    /** 404: no user with this id. */
    public static final String ERROR_NOT_FOUND = """
            {"code":"NOT_FOUND","status":404,"message":"User not found: 42",
             "correlationId":"3b9f1c2e-8d4a-4f6b-a1e7-5c0d9e2f7a18","details":[]}""";

    /** 409: the user name is taken. */
    public static final String ERROR_USERNAME_TAKEN = """
            {"code":"CONFLICT","status":409,"message":"Username already exists: grace",
             "correlationId":"9a4e7d21-0c3b-4b8f-b6d2-1e5f8a7c3d90","details":[]}""";

    /** 409: the e-mail belongs to another user. */
    public static final String ERROR_EMAIL_TAKEN = """
            {"code":"CONFLICT","status":409,"message":"E-mail already in use: grace.hopper@merlab.local",
             "correlationId":"c27b5f80-6e1d-4a93-8f0c-4d2b9e6a1f35","details":[]}""";

    /** 409: the user cannot be deleted, because a project needs an owner (C4.2). */
    public static final String ERROR_OWNS_PROJECTS = """
            {"code":"CONFLICT","status":409,"message":"User 6 still owns 2 project(s)",
             "correlationId":"71d0c6ae-3f58-4e29-a9b4-c82e6d1f7053","details":[]}""";

    /** 400: the body breaks the rules of the DTO (one detail per field). */
    public static final String ERROR_VALIDATION = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"5e8d2a6f-1b7c-4c09-9e3a-7f4b0d1c6e82",
             "details":[{"field":"email","message":"must be a well-formed email address"},
                        {"field":"password","message":"size must be between 10 and 200"}]}""";

    private UserExamples() {
    }
}
