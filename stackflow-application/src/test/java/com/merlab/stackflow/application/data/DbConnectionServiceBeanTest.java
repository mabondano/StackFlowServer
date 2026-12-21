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
package com.merlab.stackflow.application.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The messages of {@link DbConnectionServiceBean}; the rest needs a database. */
class DbConnectionServiceBeanTest {

    @Test
    void aMissingPasswordIsNamed() {
        for (String refused : new String[] {"GSS-API authentication exception", "Access denied (using password: NO)"}) {
            String message = DbConnectionServiceBean.explain(false, refused, null);
            assertTrue(message.contains("has no password") && message.endsWith(refused), message);
            assertEquals(refused, DbConnectionServiceBean.explain(true, refused, "28000"));
        }
        assertTrue(DbConnectionServiceBean.explain(false, "no", "28000").contains("has no password"));
        assertEquals("Connection refused", DbConnectionServiceBean.explain(false, "Connection refused", "08000"));
    }
}
