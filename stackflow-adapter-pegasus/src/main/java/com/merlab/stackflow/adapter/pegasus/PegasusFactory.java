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
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.merlab.stackflow.domain.error.CapabilityNotSupportedException;
import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.error.ErrorDetail;
import com.merlab.stackflow.domain.error.NotFoundException;
import com.merlab.stackflow.domain.error.ValidationFailedException;
import com.merlab.stackflow.domain.job.JobContext;
import com.merlab.stackflow.domain.rag.FactoryCatalog;
import com.merlab.stackflow.domain.rag.FactoryDraft;
import com.merlab.stackflow.domain.rag.FactoryPublication;
import com.merlab.stackflow.domain.rag.FactoryPublished;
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
import pegasus.devapp.script.ReportEvidenceCapability;
import pegasus.devapp.script.TypedDocumentScript;
import pegasus.devapp.usecase.document.corpus.DocumentComposeTemplate;
import pegasus.devapp.usecase.document.corpus.DocumentCorpusQaTemplate;
import pegasus.devapp.usecase.document.corpus.DocumentReportTemplate;
import pegasus.devapp.usecase.document.corpus.ReportScriptLanguage;
import pegasus.runtime.composition.UseCaseOperation;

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
    private static final String USE_CASE = "useCaseId";
    private static final String OPERATION = "operationId";
    private static final int MAX_SCRIPTS = 3;
    private static final String INPUT_TYPE = "inputType";
    private static final ObjectMapper JSON = new ObjectMapper();

    private final Supplier<PegasusEngine> engine;

    /** @param engine the one that runs now; it changes with a reload */
    PegasusFactory(Supplier<PegasusEngine> engine) {
        this.engine = engine;
    }

    Map<String, Object> publish(RagIndexing indexing, List<RagDocument> documents, JobContext context) {
        PegasusEngine running = engine.get();
        requirePublishing(running);
        JsonNode draft = running.factory(PATH + "analyze", DOCUMENTS, upload(documents, true), context, context);
        // A publication that has begun is finished: half of one would only be in the way
        JsonNode published = running.factory(PATH + "publish", PUBLISH,
                BodyPublishers.ofString(request(indexing, draft.path("draftId").asText()).toString()), context, null);
        return result(draft, published);
    }

    private static void requirePublishing(PegasusEngine running) {
        if (!publishing(running.get(CATALOG))) {
            throw new CapabilityNotSupportedException("PegasusRAG needs MinIO and PostgreSQL to index files: set "
                    + "PEGASUS_MINIO_ENDPOINT, PEGASUS_MINIO_BUCKET and the passwords, and start the server again");
        }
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

    @Override
    public void checkRecipe(List<FactoryPublication.Step> recipe) {
        engine.get(); // without PegasusRAG there is nothing to check with
        ArrayNode steps = JSON.createArrayNode();
        Map<String, UseCaseOperation<?, ?>> scripts = new LinkedHashMap<>();
        try {
            for (FactoryPublication.Step step : recipe) {
                if ((step.operationId() == null) == (step.script() == null)) {
                    throw new IllegalArgumentException("A step has either an operationId or a script");
                }
                if (step.script() == null) {
                    steps.add(json(step));
                    continue;
                }
                FactoryPublication.Script script = step.script();
                if (script.source() == null || script.source().isBlank()
                        || !ReportScriptLanguage.parse(script.language()).acceptsName(script.name())) {
                    throw new IllegalArgumentException("A script needs its source and a file name with the ending of "
                            + script.language());
                }
                String id = "script.step-" + (scripts.size() + 1) + ":v1";
                if (scripts.size() == MAX_SCRIPTS) {
                    throw new IllegalArgumentException("A recipe has at most " + MAX_SCRIPTS + " scripts");
                }
                scripts.put(id, TypedDocumentScript.bind(id,
                        new TypedDocumentScript.Contract(script.inputType(), script.outputType()),
                        (input, report, audit) -> input));
                steps.addObject().put(OPERATION, id).putObject("parameters");
            }
            DocumentComposeTemplate.validateAndEncode(steps, scripts::get);
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new ValidationFailedException("Request is invalid", List.of(new ErrorDetail("recipe",
                    e.getMessage() == null ? "PegasusRAG cannot run it" : e.getMessage())));
        }
    }

    private static ObjectNode json(FactoryPublication.Step step) {
        ObjectNode json = JSON.createObjectNode();
        if (step.script() == null) {
            json.put(OPERATION, step.operationId()).set("parameters", JSON.valueToTree(step.parameters()));
            return json;
        }
        FactoryPublication.Script script = step.script();
        json.putObject("script").put("language", script.language()).put("name", script.name())
                .put("source", script.source()).put(INPUT_TYPE, script.inputType()).put("outputType", script.outputType())
                .put("enableApi", script.enableApi()).put("grantEvidence", script.grantEvidence())
                .put("bindCorpus", script.bindToCorpus());
        return json;
    }

    @Override
    public Map<String, Object> publish(FactoryPublication publication, JobContext context) {
        if (publication.scripts().size() > 1
                && publication.scripts().stream().anyMatch(FactoryPublication.Script::bindToCorpus)) {
            throw new ValidationFailedException("bindToCorpus works only with one script");
        }
        PegasusEngine running = engine.get();
        requirePublishing(running);
        ObjectNode request = JSON.createObjectNode().put("approved", true).put("draftId", publication.draftId())
                .put(USE_CASE, publication.useCaseId()).put("title", publication.title())
                .put(TARGET, publication.target() == null ? "QDRANT" : publication.target())
                .put("templateId", template(publication));
        if (publication.exampleQuestion() != null) {
            request.put("exampleQuestion", publication.exampleQuestion());
        }
        if (!publication.recipe().isEmpty()) {
            ArrayNode recipe = request.putArray("recipe");
            publication.recipe().forEach(step -> recipe.add(json(step)));
        }
        if (publication.scripts().size() == 1) {
            script(request, publication.scripts().get(0));
        } else if (!publication.scripts().isEmpty()) {
            ArrayNode chain = request.putArray("scriptChain");
            for (FactoryPublication.Script script : publication.scripts()) {
                ObjectNode one = chain.addObject().put("language", script.language()).put("name", script.name())
                        .put("script", script.source());
                grants(one, "grants", script);
            }
        }
        JsonNode published = running.factory(PATH + "publish", PUBLISH, BodyPublishers.ofString(request.toString()),
                context, null);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("draftId", publication.draftId());
        for (String name : List.of(USE_CASE, "templateId", TARGET, "collection")) {
            if (published.hasNonNull(name)) {
                result.put(name, published.path(name).asText());
            }
        }
        return result;
    }

    private static String template(FactoryPublication publication) {
        if (publication.templateId() != null) {
            return publication.templateId();
        }
        if (!publication.recipe().isEmpty()) {
            return DocumentComposeTemplate.ID;
        }
        return publication.scripts().isEmpty() ? DocumentCorpusQaTemplate.ID : DocumentReportTemplate.ID;
    }

    private static void script(ObjectNode request, FactoryPublication.Script script) {
        request.put("groovyScript", script.source()).put("scriptLanguage", script.language())
                .put("groovyScriptName", script.name()).put("bindScriptToCorpus", script.bindToCorpus());
        grants(request, "scriptGrants", script);
    }

    /** Without the list the script may not call the engine at all. */
    private static void grants(ObjectNode json, String name, FactoryPublication.Script script) {
        if (script.enableApi() || script.grantEvidence()) {
            ArrayNode grants = json.putArray(name);
            if (script.grantEvidence()) {
                grants.add(ReportEvidenceCapability.ID);
            }
        }
    }

    @Override
    public List<FactoryPublished.Entry> publications() {
        JsonNode answer = engine.get().get(PATH + "publications");
        if (!"Available".equals(answer.path("registryStatus").asText())) {
            throw new CapabilityNotSupportedException("PegasusRAG cannot read its publications: PostgreSQL is "
                    + answer.path("registryStatus").asText());
        }
        List<FactoryPublished.Entry> entries = new ArrayList<>();
        for (JsonNode one : answer.path("useCases")) {
            if (!"Built-in".equals(one.path("origin").asText())) {
                entries.add(new FactoryPublished.Entry(one.path(ID).asText(), one.path("title").asText(),
                        PegasusAnswers.text(one, "family"), one.path("status").asText(), PegasusAnswers.text(one, "mode"),
                        PegasusAnswers.text(one, "retrieval")));
            }
        }
        return entries;
    }

    /** Short work that needs no model. */
    private JsonNode write(String path, ObjectNode request) {
        return engine.get().factory(PATH + path, PUBLISH, BodyPublishers.ofString(request.toString()));
    }

    @Override
    public FactoryPublished.Deletion deletion(String useCaseId) {
        JsonNode preview = write("deletion-preview", JSON.createObjectNode().put(USE_CASE, useCaseId)).path("preview");
        return new FactoryPublished.Deletion(preview.path(ID).asText(), preview.path("title").asText(),
                preview.path("revision").asText(), PegasusAnswers.texts(preview.path("cleanupCandidates")),
                PegasusAnswers.texts(preview.path("retained")));
    }

    @Override
    public void deactivate(String useCaseId, String confirm, String revision) {
        write("deactivate", JSON.createObjectNode().put(USE_CASE, useCaseId).put("typedId", confirm)
                .put("revision", revision));
    }

    @Override
    public FactoryPublished.Cleanup cleanup(String useCaseId) {
        JsonNode done = write("cleanup", JSON.createObjectNode().put(USE_CASE, useCaseId));
        Map<String, String> steps = new LinkedHashMap<>();
        done.path("steps").fields().forEachRemaining(step -> steps.put(step.getKey(), step.getValue().asText()));
        return new FactoryPublished.Cleanup(done.path("status").asText(), steps, PegasusAnswers.text(done, "failedStep"));
    }

    @Override
    public FactoryPublished.ScriptState script(String useCaseId) {
        for (JsonNode report : engine.get().get(CATALOG).path("scriptReports")) {
            if (useCaseId.equals(report.path(ID).asText())) {
                return state(report);
            }
        }
        throw new NotFoundException("Published research report not found: " + useCaseId);
    }

    private static FactoryPublished.ScriptState state(JsonNode report) {
        return new FactoryPublished.ScriptState(report.path(ID).asText(), report.path("title").asText(),
                report.path("current").asText(), report.path("language").asText(), report.path("scriptName").asText(),
                report.path("previous").asText(), report.path("previousLanguage").asText(),
                report.path("apiEnabled").asBoolean() ? report.path("scriptGrants").asText() : null);
    }

    @Override
    public FactoryPublished.ScriptState changeScript(String useCaseId, String revision,
            FactoryPublication.Script script) {
        FactoryPublished.ScriptState now = script(useCaseId);
        if (!now.revision().equals(revision)) {
            throw new ConflictException("The script was changed since; read it again");
        }
        if (script == null && now.previousRevision().isEmpty()) {
            throw new ConflictException("There is no script before this one");
        }
        ObjectNode request = JSON.createObjectNode().put(USE_CASE, useCaseId).put("expectedRevision", revision)
                .put("expectedLanguage", now.language()).put("rollback", script == null);
        if (now.grants() != null) {
            request.put("expectedGrants", now.grants());
        }
        if (script != null) {
            script(request, script);
        }
        return state(write("script-revision", request));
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
