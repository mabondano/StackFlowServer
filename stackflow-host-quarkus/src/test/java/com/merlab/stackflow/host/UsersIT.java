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

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import com.merlab.stackflow.contract.user.UserDTO;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * {@code /users} (C2.3) as a black box against the running server (R5). The test creates its own user with a
 * unique name and deletes it at the end, so the database keeps no trace.
 */
class UsersIT extends AbstractStackflowIT {

    private static final String USERS = ApiPaths.API_BASE + ApiPaths.Users.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void theLifeOfAUser() throws Exception {
        String name = "it-" + UUID.randomUUID().toString().substring(0, 8);
        String email = name + "@merlab.local";
        HttpResponse<String> created = sendJson("POST", USERS, """
                {"username":"%s","email":"%s","password":"Integration-Test-1","roles":["ANALYST"]}"""
                .formatted(name, email));
        assertEquals(201, created.statusCode(), created.body());
        UserDTO user = JSON.readValue(created.body(), UserDTO.class);
        String self = USERS + "/" + user.id();
        try {
            assertEquals(List.of("ANALYST"), user.roles());
            assertTrue(created.headers().firstValue("Location").orElse("").endsWith(self), "Location");
            assertTrue(!created.body().contains("assword"), "no password in the answer");

            assertEquals(user, JSON.readValue(get(self).body(), UserDTO.class));
            List<UserDTO> all = JSON.readValue(get(USERS).body(), new TypeReference<List<UserDTO>>() { });
            assertTrue(all.contains(user), "the list contains the new user");

            HttpResponse<String> again = sendJson("POST", USERS, """
                    {"username":"%s","email":"other-%s","password":"Integration-Test-1"}""".formatted(name, email));
            assertEquals(409, again.statusCode());
            assertEquals("CONFLICT", JSON.readValue(again.body(), ErrorDTO.class).code());

            UserDTO changed = JSON.readValue(sendJson("PUT", self, """
                    {"email":"new-%s"}""".formatted(email)).body(), UserDTO.class);
            assertEquals("new-" + email, changed.email());
            assertEquals(List.of("ANALYST"), changed.roles());

            UserDTO roles = JSON.readValue(sendJson("PUT", self + "/roles", """
                    {"roles":["VIEWER","AUDITOR"]}""").body(), UserDTO.class);
            assertEquals(List.of("AUDITOR", "VIEWER"), roles.roles());

            HttpResponse<String> invalid = sendJson("PUT", self, """
                    {"email":"not-an-email"}""");
            assertEquals(400, invalid.statusCode());
            assertEquals("VALIDATION_FAILED", JSON.readValue(invalid.body(), ErrorDTO.class).code());
        } finally {
            assertEquals(204, send("DELETE", self).statusCode());
        }
        HttpResponse<String> gone = get(self);
        assertEquals(404, gone.statusCode());
        assertEquals("NOT_FOUND", JSON.readValue(gone.body(), ErrorDTO.class).code());
    }
}
