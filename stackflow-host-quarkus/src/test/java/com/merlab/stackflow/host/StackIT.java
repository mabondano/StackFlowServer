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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.stack.RpnResultDTO;
import com.merlab.stackflow.contract.stack.StackElementDTO;
import com.merlab.stackflow.contract.stack.StackExamples;
import com.merlab.stackflow.contract.stack.StackSessionDTO;
import com.merlab.stackflow.contract.stack.StackSnapshotDTO;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@code /stack} (E2.5) as a black box against the running server (R5). */
class StackIT extends AbstractStackflowIT {

    private static final String STACK = ApiPaths.API_BASE + ApiPaths.Stack.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    private static <T> T read(int status, HttpResponse<String> answer, Class<T> type) throws Exception {
        assertEquals(status, answer.statusCode(), answer.body());
        return JSON.readValue(answer.body(), type);
    }

    @Test
    void anExpression() throws Exception {
        RpnResultDTO result = read(200, sendJson("POST", STACK + ApiPaths.Stack.EVALUATE, StackExamples.EVALUATE_VARIABLES),
                RpnResultDTO.class);
        assertEquals(List.of(StackElementDTO.ofValue("SCALAR", 27.5)), result.stack());
    }

    @Test
    void stepByStep() throws Exception {
        StackSessionDTO session = read(201, send("POST", STACK + ApiPaths.Stack.SESSIONS), StackSessionDTO.class);
        String path = STACK + ApiPaths.Stack.SESSIONS + "/" + session.id();
        assertEquals(session.id(), read(200, get(path), StackSessionDTO.class).id());
        try {
            assertEquals(2, read(200, sendJson("POST", path + "/push", StackExamples.PUSH), StackSessionDTO.class).depth());
            assertEquals(1, read(200, sendJson("POST", path + "/apply", StackExamples.APPLY),
                    StackSessionDTO.class).depth());
            assertEquals(1, read(200, get(path + "/snapshot"), StackSnapshotDTO.class).elements().size());
            assertEquals(0, read(200, send("POST", path + "/pop"), StackSessionDTO.class).depth());
        } finally {
            assertEquals(204, send("DELETE", path).statusCode());
        }
        assertEquals(404, get(path).statusCode());
    }
}
