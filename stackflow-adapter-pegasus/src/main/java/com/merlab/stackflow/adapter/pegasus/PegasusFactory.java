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
import com.merlab.stackflow.domain.rag.RagDocument;
import com.merlab.stackflow.domain.rag.RagIndexing;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Files become a use case with the UseCase Factory of PegasusRAG (J4.4): first it reads the files and keeps them in MinIO
 * as a draft, then it indexes the draft and publishes it. PegasusRAG has no other way to index files of a user.
 */
final class PegasusFactory {

    private static final String PATH = "/user-factory/";
    private static final String DOCUMENTS = "application/vnd.pegasus.documents";
    private static final String PUBLISH = "application/vnd.pegasus.publish+json";
    private static final String TARGET = "target";
    private static final ObjectMapper JSON = new ObjectMapper();

    private final PegasusEngine engine;

    PegasusFactory(PegasusEngine engine) {
        this.engine = engine;
    }

    Map<String, Object> publish(RagIndexing indexing, List<RagDocument> documents, JobContext context) {
        JsonNode catalog = engine.get(PATH + "catalog");
        if (!catalog.path("minioConfigured").asBoolean() || !catalog.path("publicationConfigured").asBoolean()) {
            throw new CapabilityNotSupportedException("PegasusRAG needs MinIO and PostgreSQL to index files: set "
                    + "PEGASUS_MINIO_ENDPOINT, PEGASUS_MINIO_BUCKET and the passwords, and start the server again");
        }
        JsonNode draft = engine.factory(PATH + "analyze", DOCUMENTS, upload(documents), context, context);
        // A publication that has begun is finished: half of one would only be in the way
        JsonNode published = engine.factory(PATH + "publish", PUBLISH,
                BodyPublishers.ofString(request(indexing, draft.path("draftId").asText()).toString()), context, null);
        return result(draft, published);
    }

    /** The size of the list as four bytes, the list, and then the files one after the other. */
    private static BodyPublisher upload(List<RagDocument> documents) {
        ObjectNode header = JSON.createObjectNode().put("mode", "minio");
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
