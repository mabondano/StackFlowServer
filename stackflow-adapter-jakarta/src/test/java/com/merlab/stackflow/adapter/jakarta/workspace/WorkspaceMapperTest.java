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
package com.merlab.stackflow.adapter.jakarta.workspace;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.workspace.WorkspaceDTO;
import com.merlab.stackflow.scenario.SavedWorkspace;
import com.merlab.stackflow.scenario.WorkspaceService;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** {@link WorkspaceMapper} (GSM4.3). */
class WorkspaceMapperTest {

    @Test
    void everyFieldArrives() {
        Instant noon = Instant.parse("2026-12-15T12:00:00Z");
        assertEquals(new WorkspaceDTO(7L, "Audio", "PROJECT", 4L, Map.of("zoom", 2), false, "2026-12-15T12:00:00Z",
                "2026-12-15T12:01:00Z"), WorkspaceMapper.toDTO(new SavedWorkspace(7, "Audio", "PROJECT", 4,
                Map.of("zoom", 2), false, noon, noon.plusSeconds(60))));
    }

    /** The contract and the service each have the limit; they cannot share it (DA-015). */
    @Test
    void bothSidesHaveTheSameLimit() {
        assertEquals(WorkspaceDTO.MAX_UI_STATE_BYTES, WorkspaceService.MAX_UI_STATE_BYTES);
    }
}
