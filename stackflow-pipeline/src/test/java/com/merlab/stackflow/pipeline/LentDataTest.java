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
package com.merlab.stackflow.pipeline;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.pipeline.PipelineDefinition;
import com.merlab.stackflow.storage.dao.ScenarioDao;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.data.DataOwner;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** {@link LentData} (GSM5.3) in project 4 of grace, whose pipeline loads signal 1. */
class LentDataTest {

    private final DataManagerService data = mock(DataManagerService.class);
    private final ScenarioDao scenarios = mock(ScenarioDao.class);
    private final LentData lent = new LentData(data, scenarios);
    private final ProgramToRun project = new ProgramToRun(
            new SavedPipeline(4, 3, true, new PipelineDefinition(List.of()), 1L, null), "grace",
            Set.of("signal:1", "signal:2"));

    @Test
    void ownDataAndAnAdmin() {
        when(data.findOwner("signal:5")).thenReturn(new DataOwner("ada"));
        assertTrue(lent.mayUse("signal:5", "ada", false, null));
        assertTrue(lent.mayUse("signal:5", "root", true, null));
        assertFalse(lent.mayUse("signal:5", "linus", false, null));
        assertFalse(lent.mayUse("signal:5", "linus", false, project));
        assertFalse(lent.mayUse("signal:9", "root", true, project), "no such data");
    }

    @Test
    void theProgramLendsOnlyTheDataOfTheOwnerOfTheProject() {
        when(data.findOwner("signal:1")).thenReturn(new DataOwner("grace"));
        when(data.findOwner("signal:2")).thenReturn(new DataOwner("ada"));
        assertTrue(lent.mayUse("signal:1", "linus", false, project));
        assertFalse(lent.mayUse("signal:1", "linus", false, null));
        assertFalse(lent.mayUse("signal:2", "linus", false, project));
    }

    @Test
    void aScenarioLendsTheDataOfItsCreator() {
        when(data.findOwner("dataset:7")).thenReturn(new DataOwner("ada"));
        assertFalse(lent.mayUse("dataset:7", "grace", false, project));
        when(scenarios.isKept(4, "DATASET", 7, "ada")).thenReturn(true);
        assertTrue(lent.mayUse("dataset:7", "grace", false, project));
        assertFalse(lent.mayUse("dataset:7", "grace", false, null));
    }

    @Test
    void dataWithoutAnOwnerNeedsAScenarioWithoutACreator() {
        when(data.findOwner("file:8")).thenReturn(new DataOwner(null));
        assertFalse(lent.mayUse("file:8", "grace", false, project));
        assertFalse(lent.mayUse("file:8", null, false, project));
        when(scenarios.isKept(4, "FILE", 8, null)).thenReturn(true);
        assertTrue(lent.mayUse("file:8", "grace", false, project));
    }
}
