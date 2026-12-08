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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.merlab.stackflow.storage.bootstrap.AdminAccountDao;
import com.merlab.stackflow.storage.bootstrap.AdminBootstrap.Action;
import com.merlab.stackflow.storage.bootstrap.AdminBootstrapBean;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

/**
 * {@code AdminBootstrapBean}, {@code AdminBootstrapStartup} and {@code V005__roles_v1.sql} (C1.7) on
 * stackflowdb_test. The bootstrap at start is off in tests, so stackflowdb_test has no administrator.
 */
@QuarkusTest
class AdminBootstrapDbTest {

    @Inject
    AdminBootstrapBean bootstrap;

    @Inject
    AdminAccountDao dao;

    @Inject
    EntityManager em;

    /** The start of the tests ran no bootstrap, even with STACKFLOW_ADMIN_PASSWORD set on this machine. */
    @Test
    void theStartOfTheTestsCreatesNoAdministrator() {
        assertFalse(dao.anyUserWithRole("ADMIN"));
        assertTrue(dao.findUserId("admin").isEmpty());
    }

    /** Rolled back at the end: stackflowdb_test keeps no administrator. */
    @Test
    @TestTransaction
    void createsTheAdministratorOnceWithItsRoleAndHash() {
        assertEquals(Action.CREATE, bootstrap.bootstrap("Pa55-w0rd!"));
        long id = dao.findUserId("admin").orElseThrow();
        String hash = (String) em.createNativeQuery("SELECT password_hash FROM users WHERE id = ?1")
                .setParameter(1, id).getSingleResult();
        assertTrue(BCrypt.checkpw("Pa55-w0rd!", hash));
        assertTrue(dao.anyUserWithRole("ADMIN"));
        assertEquals(Action.SKIP_ADMIN_EXISTS, bootstrap.bootstrap("another-password"));
    }

    @Test
    void theV1RolesAreGone() {
        List<?> names = em.createNativeQuery("SELECT name FROM roles ORDER BY name").getResultList();
        assertEquals(List.of("ADMIN", "ANALYST", "AUDITOR", "VIEWER"), names);
    }
}
