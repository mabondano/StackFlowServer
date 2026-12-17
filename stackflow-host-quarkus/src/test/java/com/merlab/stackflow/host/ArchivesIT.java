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

import com.merlab.stackflow.contract.archive.ArchiveExamples;
import com.merlab.stackflow.contract.common.ApiPaths;
import com.merlab.stackflow.contract.scenario.ScenarioExamples;
import org.junit.jupiter.api.Test;

/** {@code /archives} as a black box (M1.1): a scenario goes back to its first version. */
class ArchivesIT extends AbstractExampleIT {

    private static final String SCENARIOS = ApiPaths.API_BASE + ApiPaths.Scenarios.RESOURCE;
    private static final String ARCHIVES = ApiPaths.API_BASE + ApiPaths.Archives.RESOURCE;

    @Test
    void aScenarioGoesBack() throws Exception {
        long scenario = read(201, sendJson("POST", SCENARIOS, ScenarioExamples.CREATE_DRAFT)).get("id").asLong();
        try {
            String path = SCENARIOS + "/" + scenario;
            read(200, sendJson("PUT", path, ScenarioExamples.CREATE_DRAFT.replace("\"cutoff\":0.2", "\"cutoff\":0.4")));
            long version = read(200,
                    get(ARCHIVES + "?entityType=SCENARIO&entityId=" + scenario)).get("items").get(0).get("id")
                    .asLong();
            assertEquals(0.2, read(200,
                    get(ARCHIVES + "/" + version)).get("content").get("config").get("cutoff").asDouble());
            read(200, sendJson("POST", ARCHIVES + "/" + version + "/rollback", ArchiveExamples.ROLLBACK));
            assertEquals(0.2, read(200, get(path)).get("config").get("cutoff").asDouble());
        } finally {
            delete(SCENARIOS, scenario);
        }
    }
}
