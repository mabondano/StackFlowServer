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
package com.merlab.stackflow.adapter.jakarta.project;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.project.ProjectDTO;
import com.merlab.stackflow.contract.project.ProjectMemberDTO;
import com.merlab.stackflow.storage.entity.Projects;
import com.merlab.stackflow.storage.entity.Users;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** {@link ProjectMapper} (C4.2). */
class ProjectMapperTest {

    @Test
    void aProjectBecomesItsDto() {
        Projects project = new Projects("Audio filters", null, new Users(3L));
        project.setId(4L);
        project.setCreatedAt(Instant.parse("2026-12-10T12:00:00Z"));
        assertEquals(List.of(new ProjectDTO(4L, "Audio filters", null, 3L, "2026-12-10T12:00:00Z")),
                ProjectMapper.toDTOs(List.of(project)));
    }

    @Test
    void aMemberHasOnlyIdAndName() {
        Users buddy = new Users(4L, "buddy", "buddy@local.com", "hash");
        assertEquals(List.of(new ProjectMemberDTO(4L, "buddy")), ProjectMapper.toMemberDTOs(List.of(buddy)));
    }
}
