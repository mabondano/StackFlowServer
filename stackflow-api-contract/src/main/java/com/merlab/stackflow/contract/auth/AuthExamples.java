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
package com.merlab.stackflow.contract.auth;

/**
 * Real JSON examples of {@code /auth} (C3.2), for the OpenAPI documentation ({@code @ExampleObject}) and for
 * clients. {@code AuthExamplesTest} reads each one into its DTO and validates it: an example that does not match
 * the contract breaks the build. The token is a real HS256 JWT, made by {@code JwtCodec} with a key that signs
 * nothing else.
 */
public final class AuthExamples {

    /** {@code POST /auth/login}: the administrator, who exists on every server; only the password is missing. */
    public static final String LOGIN_ADMIN = """
            {"username":"admin","password":"your-password"}""";

    /** {@code POST /auth/login}: the user of {@code UserExamples.CREATE}; create it first with {@code POST /users}. */
    public static final String LOGIN = """
            {"username":"grace","password":"C0bol-Compiler-1959"}""";

    /** Answer of a successful login: the token for {@code Authorization: Bearer <token>}. */
    public static final String TOKEN = """
            {"token":"eyJhbGciOiJIUzI1NiJ9.eyJpc3MiOiJzdGFja2Zsb3ciLCJzdWIiOiJncmFjZSIsInJvbGVzIjpbIkFOQUxZU1QiXSwiaWF0Ijo\
            xNzk2NzU1MzI3LCJleHAiOjE3OTY3ODQxMjcsImp0aSI6IjAxYWM0OTAwLThiYmQtNGU4OC05MTEwLThhNzAxOWMzZDkyYiJ9.St\
            I86QkiDrPY-xj9Y48q-iZf5AbGNIslfhcn_95TmUg",
             "expiresAt":"2026-12-09T02:42:07Z","roles":["ANALYST"]}""";

    /** {@code GET /auth/me}: the user behind the token. */
    public static final String ME = """
            {"id":6,"username":"grace","email":"grace.hopper@merlab.local","roles":["ANALYST"]}""";

    /** 401 of a failed login: the same for an unknown user and a wrong password. */
    public static final String ERROR_LOGIN_FAILED = """
            {"code":"UNAUTHORIZED","status":401,"message":"Invalid user name or password",
             "correlationId":"e1a7c3f9-2b5d-4c8e-9f0a-6d3b8e1c4a72","details":[]}""";

    /** 401 of {@code /auth/me} without a valid token. */
    public static final String ERROR_TOKEN_INVALID = """
            {"code":"UNAUTHORIZED","status":401,"message":"Missing, invalid or expired token",
             "correlationId":"4c2e8a1d-7f3b-4b9e-a5c6-0d9f2e7b1a38","details":[]}""";

    /** 403: logged in, but the role does not allow the call (C3.4), for example an ANALYST at {@code /users}. */
    public static final String ERROR_FORBIDDEN = """
            {"code":"FORBIDDEN","status":403,"message":"Your role does not allow this call",
             "correlationId":"9e4d7b2c-5a1f-4c6e-8b3d-1f7a0c9e2d56","details":[]}""";

    /** 400: the body breaks the rules of LoginDTO. */
    public static final String ERROR_VALIDATION = """
            {"code":"VALIDATION_FAILED","status":400,"message":"Request is invalid",
             "correlationId":"8b5f1e3a-9c2d-4a7e-b0f6-3e8d1c5a2b94",
             "details":[{"field":"password","message":"must not be blank"}]}""";

    /** 400: the body is not valid JSON. */
    public static final String ERROR_INVALID_JSON = """
            {"code":"VALIDATION_FAILED","status":400,"message":"HTTP 400 Bad Request",
             "correlationId":"2d9a6f4c-1e8b-4f3a-8c7d-5b0e9a3f6c21","details":[]}""";

    private AuthExamples() {
    }
}
