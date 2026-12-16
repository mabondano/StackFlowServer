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
package com.merlab.stackflow.application.rag;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.merlab.stackflow.domain.rag.RagUseCase;
import com.merlab.stackflow.ports.PegasusRagPort;
import com.merlab.stackflow.storage.file.FileStorageService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** {@link PegasusRagServiceBean} and {@link UnavailablePegasusRag} (J1.2). */
class PegasusRagServiceBeanTest {

    private final FileStorageService files = mock(FileStorageService.class);

    @Test
    void withoutPegasusEverythingSaysSo() {
        PegasusRagPort none = new UnavailablePegasusRag();
        assertFalse(none.installed());
        assertEquals(EngineHealth.of("pegasus", HealthState.NOT_INSTALLED), none.health());
        for (Executable call : List.<Executable>of(none::reload, none::useCases, none::flows, () -> none.query(null, null),
                () -> none.runScenario("simple-qa", null), () -> none.index(null, null), none::conversations,
                () -> none.conversation("s1"), () -> none.messages("s1", 1), () -> none.clearConversation("s1"),
                () -> none.runLogs(1), () -> none.runLog("a"), () -> none.runLogText("a"), () -> none.analyzeRunLog("a"),
                new PegasusRagServiceBean(none, files)::requireInstalled)) {
            assertEquals("pegasus", assertThrows(EngineNotInstalledException.class, call).engine());
        }
    }

    @Test
    void checksTheUseCaseAndTheFiles() {
        PegasusRagPort pegasus = mock(PegasusRagPort.class);
        when(pegasus.installed()).thenReturn(true);
        when(pegasus.useCases()).thenReturn(List.of(new RagUseCase("doc-summary", "Summary", null, null, null, null)));
        when(files.exists(7)).thenReturn(true);
        PegasusRagService service = new PegasusRagServiceBean(pegasus, files);

        assertDoesNotThrow(service::requireInstalled);
        assertDoesNotThrow(() -> service.checkUseCase("doc-summary"));
        assertThrows(NotFoundException.class, () -> service.checkUseCase("coffee"));
        assertDoesNotThrow(() -> service.checkIndexing(new RagIndexing("notes", List.of("7"), false, null)));
        for (String wrong : List.of("8", "seven", "0", "99999999999999999999")) {
            assertThrows(ValidationFailedException.class,
                    () -> service.checkIndexing(new RagIndexing("notes", List.of("7", wrong), false, null)));
        }
    }
}
