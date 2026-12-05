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
package com.merlab.stackflow.contract.user;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.contract.auth.Roles;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RoleAssignmentDTOTest {

    @Test
    void readsTheDocumentedJsonShape() {
        assertEquals(new RoleAssignmentDTO(Set.of(Roles.ANALYST, Roles.AUDITOR)),
                fromJson("{\"roles\":[\"ANALYST\",\"AUDITOR\"]}", RoleAssignmentDTO.class));
    }

    @Test
    void roundTripKeepsTheRoles() {
        RoleAssignmentDTO roles = new RoleAssignmentDTO(Set.of(Roles.ADMIN));
        assertEquals(roles, roundTrip(roles, RoleAssignmentDTO.class));
    }

    @Test
    void duplicatesCollapse() {
        assertEquals(Set.of(Roles.VIEWER),
                fromJson("{\"roles\":[\"VIEWER\",\"VIEWER\"]}", RoleAssignmentDTO.class).roles());
    }

    @Test
    void atLeastOneKnownRoleIsRequired() {
        assertValid(new RoleAssignmentDTO(Set.of(Roles.VIEWER, Roles.ANALYST, Roles.AUDITOR, Roles.ADMIN)));
        assertEquals(Set.of("roles"), violatedFields(new RoleAssignmentDTO(Set.of())));
        assertEquals(Set.of("roles[].<iterable element>"), violatedFields(new RoleAssignmentDTO(Set.of("USER"))));
    }
}
