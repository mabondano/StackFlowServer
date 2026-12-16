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
package com.merlab.stackflow.adapter.pegasus;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.rag.FactoryCatalog;
import com.merlab.stackflow.domain.rag.FactoryDraft;
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagIndexing;
import com.merlab.stackflow.ports.UseCaseFactoryPort;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The UseCase Factory of PegasusRAG (J4.4, J7): first it reads the files and keeps them in MinIO as a draft, then it
 * indexes the draft and publishes it. PegasusRAG has no other way to index files of a user.
 */
final class PegasusFactory implements UseCaseFactoryPort {

    private static final String PATH = "/user-factory/";
    private static final String DOCUMENTS = "application/vnd.pegasus.documents";
    private static final String PUBLISH = "application/vnd.pegasus.publish+json";
    private static final String CATALOG = PATH + "catalog";
    private static final String TARGET = "target";
    private static final String ID = "id";
    private static final String INPUT_TYPE = "inputType";
    private static final ObjectMapper JSON = new ObjectMapper();

    private final Supplier<PegasusEngine> engine;

    /** @param engine the one that runs now; it changes with a reload */
    PegasusFactory(Supplier<PegasusEngine> engine) {
        this.engine = engine;
    }

    Map<String, Object> publish(RagIndexing indexing, List<RagDocument> documents, JobContext context) {
        PegasusEngine running = engine.get();
        if (!publishing(running.get(CATALOG))) {
            throw new CapabilityNotSupportedException("PegasusRAG needs MinIO and PostgreSQL to index files: set "
                    + "PEGASUS_MINIO_ENDPOINT, PEGASUS_MINIO_BUCKET and the passwords, and start the server again");
        }
        JsonNode draft = running.factory(PATH + "analyze", DOCUMENTS, upload(documents, true), context, context);
        // A publication that has begun is finished: half of one would only be in the way
        JsonNode published = running.factory(PATH + "publish", PUBLISH,
                BodyPublishers.ofString(request(indexing, draft.path("draftId").asText()).toString()), context, null);
        return result(draft, published);
    }

    private static boolean publishing(JsonNode catalog) {
        return catalog.path("minioConfigured").asBoolean() && catalog.path("publicationConfigured").asBoolean();
    }

    @Override
    public FactoryCatalog catalog() {
        JsonNode catalog = engine.get().get(CATALOG);
        JsonNode recipes = catalog.path("compose");
        List<FactoryCatalog.Template> templates = new ArrayList<>();
        // "localInventory" marks the templates its own page offers for documents
        catalog.path("templates").forEach(one -> templates.add(new FactoryCatalog.Template(one.path(ID).asText(),
                one.path("family").asText(), one.path("installed").asBoolean(), one.path("localInventory").asBoolean())));
        // The library lists this one apart
        templates.add(new FactoryCatalog.Template(recipes.path("templateId").asText(), "Document", true, true));
        List<FactoryCatalog.Operation> operations = new ArrayList<>();
        recipes.path("operations").forEach(one -> operations.add(new FactoryCatalog.Operation(one.path(ID).asText(),
                one.path(INPUT_TYPE).asText(), one.path("outputType").asText(),
                PegasusAnswers.texts(one.path("requiredParameters")),
                PegasusAnswers.texts(one.path("optionalParameters")))));
        List<FactoryCatalog.Language> languages = new ArrayList<>();
        catalog.path("scriptLanguages").forEach(one -> languages.add(new FactoryCatalog.Language(one.path(ID).asText(),
                one.path("label").asText(), one.path("suffix").asText())));
        List<String> scriptTypes = new ArrayList<>();
        recipes.path("scriptContracts").forEach(one -> scriptTypes.add(one.path(INPUT_TYPE).asText()));
        return new FactoryCatalog(publishing(catalog), templates, recipes.path("maxSteps").asInt(), operations, languages,
                scriptTypes);
    }

    @Override
    public FactoryDraft draft(List<RagDocument> documents) {
        PegasusEngine running = engine.get();
        boolean keep = publishing(running.get(CATALOG));
        JsonNode draft = running.factory(PATH + "analyze", DOCUMENTS, upload(documents, keep));
        List<FactoryDraft.Document> read = new ArrayList<>();
        for (JsonNode document : draft.path("documents")) {
            List<FactoryDraft.Reference> references = new ArrayList<>();
            document.path("references").forEach(link -> references.add(new FactoryDraft.Reference(
                    PegasusAnswers.text(link, "href"), PegasusAnswers.text(link, TARGET),
                    PegasusAnswers.text(link, "status"))));
            read.add(new FactoryDraft.Document(document.path("path").asText(), document.path("sections").asInt(),
                    PegasusAnswers.texts(document.path("warnings")), references));
        }
        return new FactoryDraft(draft.path("draftId").asText(), keep, draft.path("index").asText(), read);
    }

    /** The size of the list as four bytes, the list, and then the files one after the other. */
    private static BodyPublisher upload(List<RagDocument> documents, boolean keep) {
        ObjectNode header = JSON.createObjectNode().put("mode", keep ? "minio" : "local");
        var files = header.putArray("files");
        documents.forEach(file -> files.addObject().put("path", file.name()).put("size", file.sizeBytes()));
        byte[] list = header.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        List<BodyPublisher> parts = new ArrayList<>();
        parts.add(BodyPublishers.ofByteArray(ByteBuffer.allocate(Integer.BYTES + list.length).putInt(list.length).put(list)
                .array()));
        documents.forEach(file -> parts.add(BodyPublishers.ofInputStream(file.content())));
        return BodyPublishers.concat(parts.toArray(BodyPublisher[]::new));
    }

    private static ObjectNode request(RagIndexing indexing, String draft) {
        Map<String, Object> options = indexing.options();
        ObjectNode request = JSON.createObjectNode().put("approved", true).put("draftId", draft)
                .put("useCaseId", indexing.collection())
                .put("title", text(options, "title", indexing.collection())).put(TARGET, text(options, TARGET, "QDRANT"));
        String question = text(options, "exampleQuestion", null);
        if (question != null) {
            request.put("exampleQuestion", question);
        }
        return request;
    }

    private static String text(Map<String, Object> options, String name, String otherwise) {
        return options.get(name) instanceof String text && !text.isBlank() ? text.strip() : otherwise;
    }

    private static Map<String, Object> result(JsonNode draft, JsonNode published) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("useCaseId", published.path("useCaseId").asText());
        result.put("draftId", draft.path("draftId").asText());
        result.put(TARGET, published.path(TARGET).asText());
        if (published.hasNonNull("collection")) {
            result.put("collection", published.path("collection").asText());
        }
        List<Map<String, Object>> documents = new ArrayList<>();
        for (JsonNode document : draft.path("documents")) {
            Map<String, Object> one = new LinkedHashMap<>();
            one.put("path", document.path("path").asText());
            one.put("sections", document.path("sections").asInt());
            one.put("warnings", PegasusAnswers.texts(document.path("warnings")));
            documents.add(one);
        }
        result.put("documents", documents);
        return result;
    }
}
