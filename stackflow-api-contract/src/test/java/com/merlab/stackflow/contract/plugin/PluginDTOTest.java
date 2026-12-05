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
import static com.merlab.stackflow.contract.support.JsonTestSupport.roundTrip;
import static com.merlab.stackflow.contract.support.JsonTestSupport.toJson;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.assertValid;
import static com.merlab.stackflow.contract.support.ValidationTestSupport.violatedFields;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests of {@link PluginRegisterDTO} and {@link PluginDTO}. */
class PluginDTOTest {

    private static final String SHA = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";

    @Test
    void registerReadsTheDocumentedJson() {
        PluginRegisterDTO register = fromJson("{\"fileId\":\"31\",\"sha256\":\"" + SHA + "\",\"enable\":true}",
                PluginRegisterDTO.class);
        assertEquals(new PluginRegisterDTO("31", SHA, true), register);
        assertEquals(register, roundTrip(register, PluginRegisterDTO.class));
        assertValid(register);
        assertTrue(register.enableOrDefault());
        assertFalse(new PluginRegisterDTO("31", SHA, null).enableOrDefault());
    }

    @Test
    void checksumMustBeExact() {
        for (String sha : new String[] {"", SHA.toUpperCase(), SHA.substring(1), SHA + "0", SHA.replace('9', 'g'),
                "sha256:" + SHA}) {
            assertEquals(Set.of("sha256"), violatedFields(new PluginRegisterDTO("31", sha, null)), sha);
        }
        assertEquals(Set.of("fileId", "sha256"), violatedFields(new PluginRegisterDTO(" ", null, null)));
    }

    @Test
    void pluginReadsTheDocumentedJson() {
        PluginDTO plugin = new PluginDTO(3L, "trading-indicators", "1.0.0", List.of("OPERATION"), List.of("rsi", "macd"),
                "trading-indicators-1.0.0.jar", SHA, "ENABLED", null, "2026-12-05T12:00:00Z");
        String json = "{\"id\":3,\"name\":\"trading-indicators\",\"version\":\"1.0.0\",\"kinds\":[\"OPERATION\"],"
                + "\"provides\":[\"rsi\",\"macd\"],\"fileName\":\"trading-indicators-1.0.0.jar\",\"sha256\":\"" + SHA
                + "\",\"state\":\"ENABLED\",\"registeredAt\":\"2026-12-05T12:00:00Z\"}";
        assertEquals(plugin, fromJson(json, PluginDTO.class));
        assertEquals(json, toJson(plugin));
        assertValid(plugin);
        assertTrue(plugin.active());
    }

    @Test
    void everyStateAndBothKinds() {
        for (String state : new String[] {"REGISTERED", "ENABLED", "DISABLED", "FAILED"}) {
            assertValid(new PluginDTO(4L, "wav-extra", null, List.of("OPERATION", "IMPORTER"), List.of(), "p.jar", SHA,
                    state, null, "t"));
        }
        PluginDTO failed = new PluginDTO(5L, "broken", "0.1", List.of("IMPORTER"), List.of(), "broken.jar", SHA, "FAILED",
                "ClassNotFoundException: com.example.Missing", "t");
        assertEquals(failed, roundTrip(failed, PluginDTO.class));
        assertFalse(failed.active());
    }

    @Test
    void pluginFieldsAreChecked() {
        assertEquals(Set.of("id", "name", "kinds", "provides", "fileName", "sha256", "state", "registeredAt"),
                violatedFields(new PluginDTO(0L, "", null, List.of(), null, " ", "abc", "LOADED", null, "")));
        assertEquals(Set.of("kinds[0].<list element>", "provides[0].<list element>", "version", "message"),
                violatedFields(new PluginDTO(1L, "p", "v".repeat(51), List.of("EXPORTER"), List.of(""), "p.jar", SHA,
                        "FAILED", "m".repeat(501), "t")));
    }
}
