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
package com.merlab.stackflow.contract.project;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.merlab.stackflow.contract.common.ErrorDTO;
import org.junit.jupiter.api.Test;

/** Every example of {@link ProjectExamples} fits its DTO and is valid. */
class ProjectExamplesTest {

    @Test
    void everyExampleIsValid() {
        assertEquals("Audio filters", project(ProjectExamples.CREATE).name());
        assertNull(project(ProjectExamples.CREATE_MINIMAL).description());
        assertNull(project(ProjectExamples.UPDATE).id(), "the id is in the path");
        assertNotNull(project(ProjectExamples.PROJECT).createdAt());
        ProjectDTO[] list = fromJson(ProjectExamples.LIST, ProjectDTO[].class);
        assertEquals(2, list.length);
        for (ProjectDTO project : list) {
            assertValid(project);
        }
        assertEquals(400, error(ProjectExamples.ERROR_VALIDATION).status());
        assertEquals(403, error(ProjectExamples.ERROR_NOT_OWNER).status());
        assertEquals(404, error(ProjectExamples.ERROR_NOT_FOUND).status());
        assertEquals(409, error(ProjectExamples.ERROR_HAS_SIGNALS).status());
    }

    private static ProjectDTO project(String json) {
        ProjectDTO project = fromJson(json, ProjectDTO.class);
        assertValid(project);
        return project;
    }

    private static ErrorDTO error(String json) {
        ErrorDTO error = fromJson(json, ErrorDTO.class);
        assertValid(error);
        return error;
    }

    @Test
    void everyExampleOfTheMembersIsValid() {
        assertEquals(4, member(ProjectExamples.ADD_MEMBER).userId());
        assertEquals("buddy", member(ProjectExamples.MEMBER).username());
        assertEquals(2, fromJson(ProjectExamples.MEMBERS, ProjectMemberDTO[].class).length);
        assertEquals(400, error(ProjectExamples.ERROR_UNKNOWN_USER).status());
        assertEquals(403, error(ProjectExamples.ERROR_MEMBERS_NOT_OWNER).status());
        assertEquals(404, error(ProjectExamples.ERROR_NOT_A_MEMBER).status());
        assertEquals(409, error(ProjectExamples.ERROR_ALREADY_MEMBER).status());
    }

    private static ProjectMemberDTO member(String json) {
        ProjectMemberDTO member = fromJson(json, ProjectMemberDTO.class);
        assertValid(member);
        return member;
    }
}
