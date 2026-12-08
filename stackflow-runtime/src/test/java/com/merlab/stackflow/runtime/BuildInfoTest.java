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
package com.merlab.stackflow.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BuildInfoTest {

    @Test
    void mavenFillsInVersionAndBuildTime() {
        BuildInfo build = BuildInfo.current();
        assertTrue(build.version().matches("[0-9]+[.][0-9]+[.][0-9]+.*"), build.version());
        assertTrue(build.buildTime().matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z"),
                build.buildTime());
    }

    @Test
    void unfilledValuesAreUnknown() {
        BuildInfo build = BuildInfo.of("${project.version}", "${stackflow.build.time}");
        assertEquals(BuildInfo.UNKNOWN, build.version());
        assertNull(build.buildTime());
        assertEquals(BuildInfo.UNKNOWN, BuildInfo.of(null, null).version());
    }
}
