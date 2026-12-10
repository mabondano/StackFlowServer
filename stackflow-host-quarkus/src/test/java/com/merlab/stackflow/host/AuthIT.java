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
package com.merlab.stackflow.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.auth.MeDTO;
import com.merlab.stackflow.contract.auth.TokenDTO;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.user.UserDTO;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * {@code /auth} (C3.2) as a black box against the running server (R5): a user of its own logs in, asks who it is,
 * and is deleted at the end. Needs {@code stackflow.jwt.secret} in {@code config/stackflow.local.properties}.
 * C3.3: without a token the API answers 401 (AuthFilter); only health and login are public.
 */
class AuthIT extends AbstractStackflowIT {

    private static final String USERS = ApiPaths.API_BASE + ApiPaths.Users.RESOURCE;
    private static final String AUTH = ApiPaths.API_BASE + ApiPaths.Auth.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void aUserLogsInAndAsksWhoItIs() throws Exception {
        String name = "it-" + UUID.randomUUID().toString().substring(0, 8);
        HttpResponse<String> created = sendJson("POST", USERS, """
                {"username":"%s","email":"%s@merlab.local","password":"Integration-Test-1","roles":["AUDITOR"]}"""
                .formatted(name, name));
        assertEquals(201, created.statusCode(), created.body());
        UserDTO user = JSON.readValue(created.body(), UserDTO.class);
        try {
            HttpResponse<String> login = sendJsonAnonymous("POST", AUTH + ApiPaths.Auth.LOGIN, """
                    {"username":"%s","password":"Integration-Test-1"}""".formatted(name));
            assertEquals(200, login.statusCode(), "login; is stackflow.jwt.secret set? " + login.body());
            TokenDTO token = JSON.readValue(login.body(), TokenDTO.class);
            assertEquals(List.of("AUDITOR"), token.roles());
            assertEquals(3, token.token().split("\\.").length, "a JWT has three parts");

            HttpResponse<String> me = get(AUTH + ApiPaths.Auth.ME, "Authorization", "Bearer " + token.token());
            assertEquals(200, me.statusCode(), me.body());
            assertEquals(new MeDTO(user.id(), name, name + "@merlab.local", List.of("AUDITOR")),
                    JSON.readValue(me.body(), MeDTO.class));

            // C3.4: an AUDITOR reads /info, but /users is only for ADMIN
            String[] auditor = {"Authorization", "Bearer " + token.token()};
            assertEquals(200, get(ApiPaths.API_BASE + ApiPaths.Info.RESOURCE, auditor).statusCode());
            HttpResponse<String> forbidden = get(USERS, auditor);
            assertEquals(403, forbidden.statusCode(), forbidden.body());
            ErrorDTO error = JSON.readValue(forbidden.body(), ErrorDTO.class);
            assertEquals("FORBIDDEN", error.code());
            assertEquals(forbidden.headers().firstValue("X-Correlation-Id").orElse(null), error.correlationId());

            HttpResponse<String> wrong = sendJsonAnonymous("POST", AUTH + ApiPaths.Auth.LOGIN, """
                    {"username":"%s","password":"Wrong-Password-1"}""".formatted(name));
            assertEquals(401, wrong.statusCode());
            assertEquals("UNAUTHORIZED", JSON.readValue(wrong.body(), ErrorDTO.class).code());

            HttpResponse<String> noToken = getAnonymous(AUTH + ApiPaths.Auth.ME);
            assertEquals(401, noToken.statusCode());
            assertTrue(!noToken.body().contains("assword"), "no password in the answer");
        } finally {
            assertEquals(204, send("DELETE", USERS + "/" + user.id()).statusCode());
        }
    }

    @Test
    void withoutTokenOnlyHealthAndLoginAnswer() throws Exception {
        HttpResponse<String> info = getAnonymous(ApiPaths.API_BASE + ApiPaths.Info.RESOURCE, "X-Correlation-Id", "it-c33");
        assertEquals(401, info.statusCode(), info.body());
        assertEquals("Bearer", info.headers().firstValue("WWW-Authenticate").orElse(null));
        ErrorDTO error = JSON.readValue(info.body(), ErrorDTO.class);
        assertEquals("UNAUTHORIZED", error.code());
        assertEquals("it-c33", error.correlationId());
        assertEquals(401, getAnonymous(USERS).statusCode());
        assertEquals(401, getAnonymous(AUTH + ApiPaths.Auth.ME, "Authorization", "Bearer not.a.token").statusCode());
        assertEquals(200, getAnonymous(ApiPaths.API_BASE + ApiPaths.Health.RESOURCE + ApiPaths.Health.LIVE).statusCode());
        assertEquals(200, get(ApiPaths.API_BASE + ApiPaths.Info.RESOURCE).statusCode(), "with the IT account's token");
    }
}
