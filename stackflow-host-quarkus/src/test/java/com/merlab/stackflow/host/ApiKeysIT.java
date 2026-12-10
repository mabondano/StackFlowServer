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
import com.merlab.stackflow.contract.auth.ApiKeyCreatedDTO;
import com.merlab.stackflow.contract.auth.ApiKeyDTO;
import com.merlab.stackflow.contract.auth.MeDTO;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.common.ErrorDTO;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * API keys (C3.5) as a black box against the running server (R5): the IT account creates a key, a "machine" works with
 * it, and the key is deleted at the end.
 */
class ApiKeysIT extends AbstractStackflowIT {

    private static final String KEYS = ApiPaths.API_BASE + ApiPaths.ApiKeys.RESOURCE;
    private static final String ME = ApiPaths.API_BASE + ApiPaths.Auth.RESOURCE + ApiPaths.Auth.ME;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void theLifeOfAnApiKey() throws Exception {
        String name = "it-" + UUID.randomUUID().toString().substring(0, 8);
        HttpResponse<String> answer = sendJson("POST", KEYS, """
                {"name":"%s","expiresAt":"2030-12-31T23:00:00Z"}""".formatted(name));
        assertEquals(201, answer.statusCode());
        ApiKeyCreatedDTO created = JSON.readValue(answer.body(), ApiKeyCreatedDTO.class);
        String[] machine = {"X-API-Key", created.secret()};
        try {
            assertTrue(created.secret().startsWith(created.key().prefix()), "prefix");
            assertEquals("2030-12-31T23:00:00Z", created.key().expiresAt());

            HttpResponse<String> byKey = getAnonymous(ME, machine);
            assertEquals(200, byKey.statusCode(), byKey.body());
            assertEquals(JSON.readValue(get(ME).body(), MeDTO.class), JSON.readValue(byKey.body(), MeDTO.class));

            HttpResponse<String> list = get(KEYS);
            assertTrue(!list.body().contains(created.secret()), "the list never shows the secret");
            ApiKeyDTO listed = Arrays.stream(JSON.readValue(list.body(), ApiKeyDTO[].class))
                    .filter(key -> key.id() == created.key().id()).findFirst().orElseThrow();
            assertEquals(name, listed.name());
            assertTrue(listed.lastUsedAt() != null, "the use was noted");
        } finally {
            assertEquals(204, send("DELETE", KEYS + "/" + created.key().id()).statusCode());
        }
        HttpResponse<String> gone = getAnonymous(ME, machine);
        assertEquals(401, gone.statusCode());
        assertEquals("UNAUTHORIZED", JSON.readValue(gone.body(), ErrorDTO.class).code());
    }
}
