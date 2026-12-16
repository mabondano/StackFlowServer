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

import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.model.ModelExamples;
import org.junit.jupiter.api.Test;

/** {@code /models} over HTTP (H1.2): a model gets a file and gives it back. */
class ModelsIT extends AbstractExampleIT {

    private static final String MODELS = ApiPaths.API_BASE + ApiPaths.Models.RESOURCE;

    @Test
    void aModelHasAFile() throws Exception {
        long file = upload("eurusd-h1.csv", "text/csv");
        long model = 0;
        try {
            model = read(201, sendJson("POST", MODELS, ModelExamples.CREATE)).get("id").asLong();
            String files = MODELS + "/" + model + "/files";
            read(201, sendJson("POST", files, "{\"fileId\":\"" + file + "\",\"format\":\"csv\"}"));
            assertEquals(file, read(200, get(files)).get(0).get("fileId").asLong());
            assertTrue(get(files + "/" + file).body().startsWith("time,open,high,low,close,volume"));
        } finally {
            delete(MODELS, model);
            delete(FILES, file);
        }
    }
}
