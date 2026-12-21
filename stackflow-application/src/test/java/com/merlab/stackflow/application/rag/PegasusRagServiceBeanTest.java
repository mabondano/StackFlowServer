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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.domain.health.EngineHealth;
import com.merlab.stackflow.domain.health.HealthState;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.merlab.stackflow.domain.rag.RagUpload;
import com.merlab.stackflow.domain.rag.RagUseCase;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.ports.PegasusRagPort;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.file.FileStorageService;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;

/** {@link PegasusRagServiceBean} and {@link UnavailablePegasusRag} (J1.2). */
class PegasusRagServiceBeanTest {

    private final FileStorageService files = mock(FileStorageService.class);
    private final DataManagerService data = mock(DataManagerService.class);
    private final JobQueueService jobs = mock(JobQueueService.class);

    @Test
    void withoutPegasusEverythingSaysSo() {
        PegasusRagPort none = new UnavailablePegasusRag();
        assertFalse(none.installed());
        assertEquals(EngineHealth.of("pegasus", HealthState.NOT_INSTALLED), none.health());
        for (Executable call : List.<Executable>of(none::reload, none::useCases, none::flows, () -> none.query(null, null),
                () -> none.runScenario("simple-qa", null), () -> none.index(null, null, null), none::conversations,
                () -> none.conversation("s1"), () -> none.messages("s1", 1), () -> none.clearConversation("s1"),
                () -> none.runLogs(1), () -> none.runLog("a"), () -> none.runLogText("a"), () -> none.analyzeRunLog("a"),
                new PegasusRagServiceBean(none, files, data, jobs)::requireInstalled)) {
            assertEquals("pegasus", assertThrows(EngineNotInstalledException.class, call).engine());
        }
    }

    @Test
    void checksTheUseCaseAndTheFiles() throws Exception {
        PegasusRagPort pegasus = mock(PegasusRagPort.class);
        when(pegasus.installed()).thenReturn(true);
        when(pegasus.useCases()).thenReturn(List.of(new RagUseCase("doc-summary", "Summary", null, null, null, null, null)));
        when(files.exists(7)).thenReturn(true);
        PegasusRagService service = new PegasusRagServiceBean(pegasus, files, data, jobs);

        assertDoesNotThrow(service::requireInstalled);
        assertDoesNotThrow(() -> service.checkUseCase("doc-summary"));
        assertThrows(NotFoundException.class, () -> service.checkUseCase("coffee"));
        when(files.find(7)).thenReturn(file("7", "pump.md", 10));
        when(files.open(7)).thenReturn(new ByteArrayInputStream(new byte[] {1}));
        RagDocument document = service.checkIndexing(new RagIndexing("notes", List.of("7"), false, null)).get(0);
        assertEquals("pump.md", document.name());
        assertEquals(1, document.content().get().read());
        assertThrows(ConflictException.class,
                () -> service.checkIndexing(new RagIndexing("doc-summary", List.of("7"), true, null)));
        for (String wrong : List.of("8", "seven", "0", "99999999999999999999")) {
            assertThrows(ValidationFailedException.class,
                    () -> service.checkIndexing(new RagIndexing("notes", List.of("7", wrong), false, null)));
        }
    }

    @Test
    void filesInFoldersMayHaveTheSameName() {
        PegasusRagService service = new PegasusRagServiceBean(mock(PegasusRagPort.class), files, data, jobs);
        when(files.exists(anyLong())).thenReturn(true);
        when(files.find(anyLong())).thenReturn(file("7", "manual.md", 10));
        RagUpload a = new RagUpload("7", "a/manual.md");

        assertEquals(List.of("a/manual.md", "b/manual.md", "manual.md"), service.checkUploads(List.of(a,
                new RagUpload("8", "b/manual.md"), new RagUpload("9", null))).stream().map(RagDocument::name).toList());
        for (String wrong : List.of("a/manual.md", "b/manual.wav")) {
            assertThrows(ValidationFailedException.class,
                    () -> service.checkUploads(List.of(a, new RagUpload("8", wrong))), wrong);
        }
    }

    @Test
    void onlyFilesPegasusReadsAreTaken() {
        PegasusRagService service = new PegasusRagServiceBean(mock(PegasusRagPort.class), files, data, jobs);
        for (StoredFile wrong : List.of(file("8", "song.wav", 10), file("8", "empty.txt", 0), file("8", "pump.md", 10),
                file("8", "large.pdf", 21L << 20))) {
            when(files.exists(anyLong())).thenReturn(true);
            when(files.find(7)).thenReturn(file("7", "pump.md", 10));
            when(files.find(8)).thenReturn(wrong);
            assertThrows(ValidationFailedException.class,
                    () -> service.checkIndexing(new RagIndexing("notes", List.of("7", "8"), false, null)), wrong.toString());
        }
    }

    @Test
    void anAnswerBecomesAFileOrADataset() {
        PegasusRagService service = new PegasusRagServiceBean(mock(PegasusRagPort.class), files, data, jobs);
        JobId id = question(JobType.RAG_QUERY, Optional.of(JobResult.success(
                Map.of("finalOutput", "[{\"a\":1},{\"a\":2}]", "artifacts", List.of()))));
        when(files.store(any(), eq("rag-" + id + ".json"), eq("application/json"), eq("merly")))
                .thenReturn(file("9", "x", 1));
        assertEquals("file:9", service.export("merly", false, id, "JSON", false, " "));
        when(files.store(any(), eq("my.csv"), eq("text/csv"), eq("merly"))).thenReturn(file("10", "x", 1));
        assertEquals("file:10", service.export("merly", false, id, "CSV", false, "my.csv"));

        ArgumentCaptor<StackElement> table = ArgumentCaptor.forClass(StackElement.class);
        when(data.save(eq("merly"), table.capture(), eq("dataset:numbers"))).thenReturn("dataset:14");
        assertEquals("dataset:14", service.export("merly", false, id, "JSON", true, "numbers"));
        assertEquals("JOB", table.getValue().meta().get("origin"));
        assertEquals(id.toString(), table.getValue().meta().get("jobId"));
    }

    @Test
    void onlyAnAnswerOfPegasusIsExported() {
        PegasusRagService service = new PegasusRagServiceBean(mock(PegasusRagPort.class), files, data, jobs);
        for (JobId id : List.of(question(JobType.ML_PIPELINE, Optional.of(JobResult.success(Map.of()))),
                question(JobType.RAG_QUERY, Optional.empty()),
                question(JobType.RAG_SCENARIO, Optional.of(JobResult.failure("ENGINE_UNAVAILABLE", "away"))))) {
            assertThrows(ConflictException.class, () -> service.export("merly", false, id, "JSON", false, null));
        }
    }

    private JobId question(JobType type, Optional<JobResult> result) {
        Job job = Job.create(type, Map.of(), null, "merly", Instant.EPOCH);
        when(jobs.get("merly", false, job.id())).thenReturn(job);
        when(jobs.result("merly", false, job.id())).thenReturn(result);
        return job.id();
    }

    private static StoredFile file(String id, String name, long size) {
        return new StoredFile(id, name, "text/plain", size, "0", Instant.EPOCH, "UPLOAD", "merly");
    }
}
