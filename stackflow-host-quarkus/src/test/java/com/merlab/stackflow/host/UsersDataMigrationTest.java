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

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

/**
 * {@code V006__users_v1_data.sql} (C2.3): every user fits {@code UserDTO}, with a creation time and at least one
 * role. Also holds for stackflowdb after the migration (users of v1).
 */
@QuarkusTest
class UsersDataMigrationTest {

    @Inject
    EntityManager em;

    private long count(String sql) {
        return ((Number) em.createNativeQuery(sql).getSingleResult()).longValue();
    }

    @Test
    void everyUserHasACreationTime() {
        assertEquals(0, count("SELECT COUNT(*) FROM users WHERE created_at IS NULL"));
    }

    @Test
    void everyUserHasARole() {
        assertEquals(0, count("SELECT COUNT(*) FROM users u "
                + "WHERE NOT EXISTS (SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id)"));
    }
}
