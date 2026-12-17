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
package com.merlab.stackflow.contract.plugin;

import static com.merlab.stackflow.contract.support.JsonTestSupport.fromJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.merlab.stackflow.contract.common.ErrorDTO;
import java.util.List;
import org.junit.jupiter.api.Test;

class PluginExamplesTest {

    @Test
    void theExamplesFitTheirClasses() {
        assertValid(fromJson(PluginExamples.REGISTER, PluginRegisterDTO.class));
        for (String plugin : List.of(PluginExamples.ENABLED, PluginExamples.DISABLED, PluginExamples.FAILED)) {
            assertValid(fromJson(plugin, PluginDTO.class));
        }
        assertEquals(1, fromJson(PluginExamples.LIST, PluginDTO[].class).length);
        for (String error : List.of(PluginExamples.ERROR_FILE, PluginExamples.ERROR_CHECKSUM,
                PluginExamples.ERROR_NOT_FOUND)) {
            assertValid(fromJson(error, ErrorDTO.class));
        }
    }
}
