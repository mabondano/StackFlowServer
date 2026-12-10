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
package com.merlab.stackflow.application.project;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** {@link ProjectAccessPolicy} (C4.4): user 6 owns the project, user 7 is a member, user 8 a stranger. */
class ProjectAccessPolicyTest {

    @ParameterizedTest(name = "user {0}, admin {1}: see {2}, manage {3}")
    @CsvSource({
        "6, false, true,  true",
        "7, false, true,  false",
        "8, false, false, false",
        "6, true,  true,  true",
        "7, true,  true,  true",
        "8, true,  true,  true"})
    void whoMayDoWhat(long user, boolean admin, boolean see, boolean manage) {
        assertEquals(see, ProjectAccessPolicy.maySee(admin, user, 6, id -> id == 7));
        assertEquals(manage, ProjectAccessPolicy.mayManage(admin, user, 6));
    }

    @Test
    void theMembersAreNotLoadedForOwnerAndAdmin() {
        assertTrue(ProjectAccessPolicy.maySee(false, 6, 6, id -> fail("not needed")));
        assertTrue(ProjectAccessPolicy.maySee(true, 8, 6, id -> fail("not needed")));
    }
}
