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
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.Test;

class ProjectMemberDTOTest {

    @Test
    void roundTripKeepsAllFields() {
        ProjectMemberDTO member = new ProjectMemberDTO(3L, "ana");
        assertEquals(member, roundTrip(member, ProjectMemberDTO.class));
    }

    @Test
    void requestNeedsOnlyTheUserId() {
        ProjectMemberDTO request = fromJson("{\"userId\":3}", ProjectMemberDTO.class);
        assertEquals(new ProjectMemberDTO(3L, null), request);
        assertValid(request);
    }

    @Test
    void userIdIsRequiredAndPositive() {
        assertEquals(Set.of("userId"), violatedFields(new ProjectMemberDTO(null, "ana")));
        assertEquals(Set.of("userId"), violatedFields(new ProjectMemberDTO(0L, "ana")));
    }
}
