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
import static org.junit.jupiter.api.Assertions.assertNotNull;

import jakarta.ws.rs.ApplicationPath;
import org.junit.jupiter.api.Test;

/** Unit test (no server): the REST application is mounted at {@code /api/v1}. */
class StackflowApplicationTest {

    @Test
    void restApiIsMountedAtApiV1() {
        ApplicationPath path = StackflowApplication.class.getAnnotation(ApplicationPath.class);

        assertNotNull(path, "StackflowApplication carries @ApplicationPath");
        assertEquals("/api/v1", path.value());
    }
}
