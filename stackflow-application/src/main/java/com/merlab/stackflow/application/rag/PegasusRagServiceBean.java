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

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.EngineNotInstalledException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.file.StoredFile;
import com.merlab.stackflow.domain.job.Job;
import com.merlab.stackflow.domain.job.JobId;
import com.merlab.stackflow.domain.job.JobResult;
import com.merlab.stackflow.domain.job.JobType;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.merlab.stackflow.domain.rag.RagSource;
import com.merlab.stackflow.domain.rag.RagUpload;
import com.merlab.stackflow.domain.stack.StackElement;
import com.merlab.stackflow.jobs.JobQueueService;
import com.merlab.stackflow.ports.PegasusRagPort;
import com.merlab.stackflow.storage.data.DataManagerService;
import com.merlab.stackflow.storage.file.FileStorageService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** {@link PegasusRagService}. */
@ApplicationScoped
public class PegasusRagServiceBean implements PegasusRagService {

    /** What PegasusRAG takes; it checks it again. */
    private static final Pattern DOCUMENT =
            Pattern.compile("[^\\p{Cntrl}:]+\\.(txt|md|html|htm|pdf)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ID = Pattern.compile("[1-9][0-9]{0,17}");
    private static final Map<String, String> MEDIA_TYPES = Map.of("mid", "audio/midi", "wav", "audio/wav", "png",
            "image/png", "json", "application/json", "md", "text/markdown", "csv", "text/csv", "txt", "text/plain");
    private static final long MAX_FILE = 20L << 20;
    private static final long MAX_ALL = 100L << 20;

    private final PegasusRagPort pegasus;
    private final FileStorageService files;
    private final DataManagerService data;
    private final JobQueueService jobs;

    @Inject
    public PegasusRagServiceBean(PegasusRagPort pegasus, FileStorageService files, DataManagerService data,
            JobQueueService jobs) {
        this.pegasus = pegasus;
        this.files = files;
        this.data = data;
        this.jobs = jobs;
    }

    @Override
    public void requireInstalled() {
        if (!pegasus.installed()) {
            throw new EngineNotInstalledException(PegasusRagPort.ENGINE);
        }
    }

    @Override
    public void checkUseCase(String useCaseId) {
        if (pegasus.useCases().stream().noneMatch(useCase -> useCase.id().equals(useCaseId))) {
            throw new NotFoundException("Use case of PegasusRAG not found: " + useCaseId);
        }
    }

    @Override
    public List<RagDocument> checkIndexing(RagIndexing indexing) {
        List<RagDocument> documents = checkFiles(indexing.fileIds());
        checkFree(indexing.collection());
        return documents;
    }

    @Override
    public void checkFree(String useCaseId) {
        if (pegasus.useCases().stream().anyMatch(useCase -> useCase.id().equals(useCaseId))) {
            throw new ConflictException("PegasusRAG has a use case " + useCaseId
                    + "; it cannot add files to it or replace it. Take another name");
        }
    }

    @Override
    public RagDocument file(String username, String id) {
        if (!ID.matcher(id).matches() || !files.exists(Long.parseLong(id))
                || !username.equals(files.find(Long.parseLong(id)).owner())) {
            throw new NotFoundException("File not found: " + id);
        }
        StoredFile file = files.find(Long.parseLong(id));
        return new RagDocument(file.fileName(), file.sizeBytes(), () -> files.open(Long.parseLong(id)));
    }

    @Override
    public List<RagSource> store(String username, List<RagDocument> made) {
        List<RagSource> stored = new ArrayList<>();
        for (RagDocument file : made) {
            String ending = file.name().substring(file.name().lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
            StoredFile one = files.store(file.content().get(), file.name(), MEDIA_TYPES.get(ending), username);
            stored.add(new RagSource(RagSource.FILE, "file:" + one.id(), 0, file.name()));
        }
        return stored;
    }

    @Override
    public List<RagDocument> checkUploads(List<RagUpload> uploads) {
        List<RagDocument> documents = new ArrayList<>();
        Set<String> names = new HashSet<>();
        long all = 0;
        for (RagUpload upload : uploads) {
            String id = upload.fileId();
            if (!ID.matcher(id).matches() || !files.exists(Long.parseLong(id))) {
                throw wrongFile("there is no file " + id);
            }
            StoredFile file = files.find(Long.parseLong(id));
            String name = upload.path() == null ? file.fileName() : upload.path();
            if (!DOCUMENT.matcher(name).matches()) {
                throw wrongFile("PegasusRAG reads txt, md, html and pdf, not " + name);
            }
            if (!names.add(name)) {
                throw wrongFile("two files are " + name);
            }
            all += file.sizeBytes();
            if (file.sizeBytes() == 0 || file.sizeBytes() > MAX_FILE || all > MAX_ALL) {
                throw wrongFile(name + ": a file must have 1 byte to 20 MB, and all together 100 MB");
            }
            documents.add(new RagDocument(name, file.sizeBytes(), () -> files.open(Long.parseLong(id))));
        }
        return documents;
    }

    @Override
    public String export(String username, boolean admin, JobId id, String format, boolean dataset, String name) {
        Job job = jobs.get(username, admin, id);
        if (job.type() != JobType.RAG_QUERY && job.type() != JobType.RAG_SCENARIO) {
            throw new ConflictException("Job " + id + " is " + job.type() + ", not a question to PegasusRAG");
        }
        if (!(jobs.result(username, admin, id).filter(result -> result.success()).map(JobResult::value).orElse(null)
                instanceof Map<?, ?> answer)) {
            throw new ConflictException("Job " + id + " has no answer: it failed or was cancelled");
        }
        String called = name == null || name.isBlank() ? "rag-" + id : name.strip();
        if (dataset) {
            StackElement table = RagResultExporter.dataset(answer, format);
            Map<String, Object> meta = new LinkedHashMap<>(table.meta());
            meta.put("format", format);
            meta.put("origin", "JOB");
            meta.put("jobId", id.toString());
            return data.save(username, new StackElement(table.type(), null, table.value(), meta), "dataset:" + called);
        }
        boolean json = RagResultExporter.JSON.equals(format);
        String ending = json ? ".json" : ".csv";
        return "file:" + files.store(new ByteArrayInputStream(RagResultExporter.file(answer, format)),
                called.endsWith(ending) ? called : called + ending, json ? "application/json" : "text/csv", username).id();
    }

    private static ValidationFailedException wrongFile(String message) {
        return new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("fileIds", message)));
    }
}
