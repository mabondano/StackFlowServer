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
package com.merlab.stackflow.storage.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.storage.bootstrap.AdminBootstrap.Action;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The rules of the initial administrator (C1.7). */
class AdminBootstrapTest {

    @Test
    void withoutPasswordNothingHappens() {
        assertEquals(Action.SKIP_NO_PASSWORD, AdminBootstrap.decide(null, false, Optional.empty()));
        assertEquals(Action.SKIP_NO_PASSWORD, AdminBootstrap.decide("  ", false, Optional.of(1L)));
    }

    @Test
    void anExistingAdministratorIsNeverTouched() {
        assertEquals(Action.SKIP_ADMIN_EXISTS, AdminBootstrap.decide("Pa55-w0rd!", true, Optional.of(1L)));
        assertEquals(Action.SKIP_ADMIN_EXISTS, AdminBootstrap.decide("Pa55-w0rd!", true, Optional.empty()));
    }

    @Test
    void theV1UserAdminIsPromoted() {
        assertEquals(Action.PROMOTE_EXISTING, AdminBootstrap.decide("Pa55-w0rd!", false, Optional.of(1L)));
    }

    @Test
    void withoutUserAdminItIsCreated() {
        assertEquals(Action.CREATE, AdminBootstrap.decide("Pa55-w0rd!", false, Optional.empty()));
    }
}
