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
import com.merlab.stackflow.contract.common.InfoDTO;
import com.merlab.stackflow.contract.common.PageDTO;
import com.merlab.stackflow.contract.operation.OperationDTO;
import com.merlab.stackflow.contract.operation.OperationExamples;
import com.merlab.stackflow.contract.operation.OperationRequests;
import com.merlab.stackflow.contract.operation.OperationResultDTO;
import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** {@code /operations} (E3) as a black box against the running server (R5). */
class OperationsIT extends AbstractStackflowIT {

    private static final String OPERATIONS = ApiPaths.API_BASE + ApiPaths.Operations.RESOURCE;

    /** Default Jackson: an unknown field is an error, so extra fields in the response fail the test. */
    private static final ObjectMapper JSON = new ObjectMapper();

    private static HttpResponse<String> ok(HttpResponse<String> answer) {
        assertEquals(200, answer.statusCode(), answer.body());
        return answer;
    }

    /** {@code /info} counts what {@code /operations} lists (E3.4). */
    @Test
    void infoCountsThem() throws Exception {
        InfoDTO info = JSON.readValue(ok(get(ApiPaths.API_BASE + ApiPaths.Info.RESOURCE)).body(), InfoDTO.class);
        assertEquals(Set.of("rpnOperations", "algorithms", "examples"), info.counts().keySet());
        PageDTO<OperationDTO> page = JSON.readValue(ok(get(OPERATIONS + "?limit=1")).body(),
                new TypeReference<PageDTO<OperationDTO>>() {
                });
        assertEquals(page.total() - 9, info.counts().get("rpnOperations") + info.counts().get("algorithms"));
    }

    /** The examples of Swagger (E5) against the packaged server; {@code save} would leave a signal in its database. */
    @Test
    void runsEveryExample() throws Exception {
        for (OperationRequests.Request example : OperationRequests.ALL) {
            if (!example.token().equals("save")) {
                String path = OPERATIONS + "/" + URLEncoder.encode(example.token(), StandardCharsets.UTF_8) + "/execute";
                Object answer = DirectOperation.answer(ok(sendJson("POST", path, example.body())).body());
                if (!example.token().startsWith("gnorm")) { // random numbers
                    assertEquals(DirectOperation.run(example), answer, example.name());
                }
            }
        }
    }

    @Test
    void listsFindsAndRuns() throws Exception {
        PageDTO<OperationDTO> page = JSON.readValue(ok(get(OPERATIONS + "?q=fft&source=MERLABCORE_RPN")).body(),
                new TypeReference<PageDTO<OperationDTO>>() {
                });
        OperationDTO fft = JSON.readValue(ok(get(OPERATIONS + "/fft")).body(), OperationDTO.class);
        assertTrue(page.items().contains(fft));
        assertEquals("/", JSON.readValue(ok(get(OPERATIONS + "/%2F")).body(), OperationDTO.class).token());

        assertEquals(JSON.readValue(OperationExamples.RESULT_FFT, OperationResultDTO.class), JSON.readValue(
                ok(sendJson("POST", OPERATIONS + "/fft/execute", OperationExamples.EXECUTE_FFT)).body(),
                OperationResultDTO.class));
        assertEquals(404, get(OPERATIONS + "/smooth").statusCode());
    }
}
